package com.tiestoettoet.create_train_parts.foundation.mixin.compat.electroenergetics;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import com.tiestoettoet.create_train_parts.compat.electroenergetics.ElectroEnergeticsTrains;
import com.tiestoettoet.create_train_parts.content.trains.catenary.ClientCatenary;
import com.tiestoettoet.create_train_parts.content.trains.catenary.ElectricTrain;
import com.tiestoettoet.create_train_parts.content.trains.catenary.PantographMovementBehaviour;

import net.minecraft.world.phys.Vec3;

/**
 * Lets the pantographs of Create: Electro Energetics run under our wires.
 * Raised, which they are unless the train's controls lower them, they reach
 * up to a live wire of ours as to their own, and power our electric trains
 * as our pantographs do. Under that mod's own wires they power our electric
 * trains too, when it gives them enough voltage, see ElectroEnergeticsTrains.
 */
@Mixin(targets = "com.george_vi.electroenergetics.content.railway_electrification.pantograph.PantographMovementBehaviour",
	remap = false)
public class PantographMovementBehaviourMixin {

	/** How far sideways of its head a wire still touches it. */
	private static final double REACH = 1;
	/** Its furthest stretch, as in its own search for a wire. */
	private static final float MAX_EXTENSION = 2.7f;

	@Shadow
	Vec3 getConnectorPos(float extensionState, MovementContext context) {
		throw new AssertionError();
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void create_train_parts$reachOurWire(MovementContext context, CallbackInfo ci) {
		if (context.position == null || context.world == null || context.disabled
			|| !(context.contraption.entity instanceof CarriageContraptionEntity))
			return;
		// straight under its head, from the floor up to its furthest stretch
		Vec3 folded = getConnectorPos(0, context);
		Vec3 base = new Vec3(folded.x, context.position.y - .5, folded.z);
		double maxRise = getConnectorPos(MAX_EXTENSION, context).y - base.y;

		if (!context.world.isClientSide) {
			PantographMovementBehaviour.touchServer(context, base, REACH, maxRise);
			Train train = ((CarriageContraptionEntity) context.contraption.entity).getCarriage() == null ? null
				: ((CarriageContraptionEntity) context.contraption.entity).getCarriage().train;
			// only our electric trains: that mod runs its own trains itself
			if (train != null && ((ElectricTrain) train).createTrainParts$isElectricOnly()
				&& ElectroEnergeticsTrains.poweredByTheirWire(train))
				((ElectricTrain) train).createTrainParts$touchWire(context.world.getGameTime(), 1);
			return;
		}
		double rise = ClientCatenary.liveWireRise(context.world, base, REACH, maxRise);
		if (Double.isNaN(rise)) {
			// raised to one of its own wires: the client's copy of the train
			// learns it for the speedometer
			if (context.blockEntityData.getFloat("ExtensionState") > 0)
				PantographMovementBehaviour.touchWire(context);
			return;
		}
		PantographMovementBehaviour.touchClient(context, base, REACH, maxRise);
		double wire = base.y + rise;
		// it already reaches for one of its own wires, lower than ours
		float theirs = context.blockEntityData.getFloat("ExtensionState");
		if (theirs > 0 && getConnectorPos(theirs, context).y <= wire)
			return;
		// the stretch that puts its head at our wire, found as it finds its own
		float lo = 0, hi = MAX_EXTENSION;
		for (int i = 0; i < 20; i++) {
			float m1 = lo + (hi - lo) / 3, m2 = hi - (hi - lo) / 3;
			if (Math.abs(getConnectorPos(m1, context).y - wire) < Math.abs(getConnectorPos(m2, context).y - wire))
				hi = m2;
			else
				lo = m1;
		}
		context.blockEntityData.putFloat("ExtensionState", (lo + hi) / 2);
	}

}
