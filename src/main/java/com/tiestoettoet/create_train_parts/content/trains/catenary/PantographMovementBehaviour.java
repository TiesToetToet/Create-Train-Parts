package com.tiestoettoet.create_train_parts.content.trains.catenary;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import com.tiestoettoet.create_train_parts.compat.ForeignWires;
import com.tiestoettoet.create_train_parts.infrastructure.config.CTPServerConfig;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Raises the pantograph to a live wire above it and tells the train it is touching one. */
public class PantographMovementBehaviour implements MovementBehaviour {

	@Override
	public boolean disableBlockEntityRendering() {
		return true;
	}

	@Override
	public boolean mustTickWhileDisabled() {
		return true;
	}

	@Override
	public void tick(MovementContext context) {
		if (context.position == null || context.world == null)
			return;
		Vec3 base = context.position.subtract(0, .5, 0);

		if (context.world.isClientSide) {
			double reach = Pantograph.reach(context.state);
			double maxRise = Pantograph.maxRise(context.state);
			double rise = ClientCatenary.liveWireRise(context.world, base, reach, maxRise);
			if (Double.isNaN(rise))
				rise = ForeignWires.rise(context.world, base, reach, maxRise);
			LerpedFloat angle = animation(context);
			angle.chase(Double.isNaN(rise) ? Pantograph.FOLDED : Pantograph.angleFor(rise, Pantograph.width(context.state)),
				.2, LerpedFloat.Chaser.EXP);
			angle.tickChaser();
			if (Double.isNaN(rise))
				return;
			if (Math.abs(angle.getValue() - angle.getChaseTarget()) < 2)
				spark(context, base.add(0, rise, 0));
			// the client's copy of the train learns it too, for the speedometer
			touchWire(context);
			return;
		}

		touchServer(context, base, Pantograph.reach(context.state), Pantograph.maxRise(context.state));
	}

	/**
	 * On the server: if a wire is within reach above the point, tells the
	 * train it touches one, and loads the wire's generators with what the
	 * train draws. Also used for other mods' pantographs on our trains.
	 */
	public static void touchServer(MovementContext context, Vec3 base, double reach, double maxRise) {
		CatenaryNetwork network = CatenaryNetwork.get((ServerLevel) context.world);
		CatenaryNetwork.Contact contact = network.findContact(base, reach, maxRise);
		if (!(context.contraption.entity instanceof CarriageContraptionEntity entity) || entity.getCarriage() == null)
			return;
		Train train = entity.getCarriage().train;
		if (contact == null) {
			// other mods' wires need no power: a train under one just runs
			if (!Double.isNaN(ForeignWires.rise(context.world, base, reach, maxRise)))
				((ElectricTrain) train).createTrainParts$touchWire(context.world.getGameTime(), 1);
			return;
		}
		if (!((ElectricTrain) train).createTrainParts$touchWire(context.world.getGameTime(), contact.voltage()))
			return;
		double load = trainLoad(train);
		// charging accumulators draw too
		double perUnit = CTPServerConfig.ENERGY_PER_STRESS_UNIT.get();
		if (perUnit > 0)
			load += ((ElectricTrain) train).createTrainParts$battery().chargeWanted() / perUnit;
		if (load > 0)
			network.addLoad(contact.grid(), load, context.world.getGameTime());
	}

	/**
	 * What a train draws from the wire's generators, in stress units: most
	 * while speeding up, some to keep going, nothing standing still.
	 */
	public static double trainLoad(Train train) {
		return Math.abs(train.targetSpeed) > Math.abs(train.speed) + 1e-4
			? CTPServerConfig.ELECTRIC_TRAIN_LOAD_ACCELERATING.get()
			: Math.abs(train.speed) > 1e-3 ? CTPServerConfig.ELECTRIC_TRAIN_LOAD_CRUISING.get() : 0;
	}

	/** On the client: if a live wire is within reach above the point, tells the client's copy of the train. */
	public static void touchClient(MovementContext context, Vec3 base, double reach, double maxRise) {
		double rise = ClientCatenary.liveWireRise(context.world, base, reach, maxRise);
		if (Double.isNaN(rise))
			rise = ForeignWires.rise(context.world, base, reach, maxRise);
		if (!Double.isNaN(rise))
			touchWire(context);
	}

	/** Lets the client's copy of the train know it touches a wire, for the speedometer. */
	private static void touchWire(MovementContext context) {
		if (context.contraption.entity instanceof CarriageContraptionEntity entity && entity.getCarriage() != null)
			((ElectricTrain) entity.getCarriage().train).createTrainParts$touchWire(context.world.getGameTime(), 1);
	}

	/** Blue sparks where the head runs along the wire: almost none standing still, more the faster it goes. */
	private static void spark(MovementContext context, Vec3 contact) {
		RandomSource random = context.world.random;
		double speed = context.motion == null ? 0 : context.motion.length();
		if (random.nextFloat() > .01f + speed * 1.5f)
			return;
		int count = 1 + random.nextInt(1 + (int) (speed * 4));
		for (int i = 0; i < count; i++)
			PantographSparks.spawn(contact.add((random.nextDouble() - .5) * .4, 0, (random.nextDouble() - .5) * .4),
				new Vec3((random.nextDouble() - .5) * .2, random.nextDouble() * .1, (random.nextDouble() - .5) * .2));
	}

	private static LerpedFloat animation(MovementContext context) {
		if (context.temporaryData instanceof LerpedFloat angle)
			return angle;
		LerpedFloat angle = LerpedFloat.linear().startWithValue(Pantograph.FOLDED);
		context.temporaryData = angle;
		return angle;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderInContraption(MovementContext context, VirtualRenderWorld renderWorld,
		ContraptionMatrices matrices, MultiBufferSource buffer) {
		float angle = animation(context).getValue(AnimationTickHolder.getPartialTicks());
		int light = LevelRenderer.getLightColor(renderWorld, context.localPos);
		Pantograph.render(Pantograph.yRot(context.state), angle, Pantograph.isWooden(context.state),
			Pantograph.width(context.state), (partial, transform) -> {
			SuperByteBuffer sbb = CachedBuffers.partial(partial, context.state)
				.transform(matrices.getModel());
			transform.accept(sbb);
			sbb.light(light)
				.useLevelLight(context.world, matrices.getWorld())
				.renderInto(matrices.getViewProjection(), buffer.getBuffer(RenderType.cutout()));
		});
	}

}
