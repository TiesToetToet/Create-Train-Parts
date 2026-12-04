package com.tiestoettoet.create_train_parts.content.trains.bogey;

import java.util.List;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.trains.bogey.BogeyVisual;
import com.simibubi.create.foundation.render.SpecialModels;
import com.tiestoettoet.create_train_parts.AllPartialModels;

import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;

/**
 * Draws a Jacobs bogey with Flywheel, the same way {@link JacobsBogeyRenderer}
 * does without it.
 */
public class JacobsBogeyVisual implements BogeyVisual {

	private final TransformedInstance shaft1;
	private final TransformedInstance shaft2;
	/** Every frame the bogey may draw; only the one in use is shown. */
	private final TransformedInstance frame;
	private final TransformedInstance joint;
	private final TransformedInstance jointWide;
	/** Behind and in front of the bogey's centre, along its length. */
	private final TransformedInstance wheelBehind;
	private final TransformedInstance wheelAhead;

	public JacobsBogeyVisual(VisualizationContext ctx, float partialTick, boolean inContraption) {
		var shafts = ctx.instancerProvider()
			.instancer(InstanceTypes.TRANSFORMED, Models.partial(com.simibubi.create.AllPartialModels.SHAFT));
		var wheels = ctx.instancerProvider()
			.instancer(InstanceTypes.TRANSFORMED, SpecialModels.smoothLit(AllPartialModels.JACOBS_BOGEY_WHEELS));
		shaft1 = shafts.createInstance();
		shaft2 = shafts.createInstance();
		frame = create(ctx, AllPartialModels.JACOBS_BOGEY_FRAME);
		joint = create(ctx, AllPartialModels.JACOBS_BOGEY_JOINT);
		jointWide = create(ctx, AllPartialModels.JACOBS_BOGEY_JOINT_WIDE);
		wheelBehind = wheels.createInstance();
		wheelAhead = wheels.createInstance();
	}

	private static TransformedInstance create(VisualizationContext ctx, PartialModel model) {
		return ctx.instancerProvider()
			.instancer(InstanceTypes.TRANSFORMED, SpecialModels.smoothLit(model))
			.createInstance();
	}

	@Override
	public void update(CompoundTag bogeyData, float wheelAngle, PoseStack poseStack) {
		JacobsBogey.Half half = JacobsBogey.read(bogeyData);
		poseStack.pushPose();
		if (half != null)
			poseStack.translate(0, 0, half.offset());

		// On its own it is a regular small bogey
		if (half == null) {
			shaft(shaft1, poseStack, 0, wheelAngle);
			shaft(shaft2, poseStack, -1, wheelAngle);
		} else {
			shaft1.setZeroTransform().setChanged();
			shaft2.setZeroTransform().setChanged();
		}

		PartialModel shown = half == null || half.drawFrame() ? JacobsBogeyRenderer.frame(half) : null;
		frame(frame, poseStack, shown == AllPartialModels.JACOBS_BOGEY_FRAME);
		frame(joint, poseStack, shown == AllPartialModels.JACOBS_BOGEY_JOINT);
		frame(jointWide, poseStack, shown == AllPartialModels.JACOBS_BOGEY_JOINT_WIDE);

		wheel(wheelBehind, poseStack, -1, half, wheelAngle);
		wheel(wheelAhead, poseStack, 1, half, wheelAngle);
		poseStack.popPose();
	}

	private static void shaft(TransformedInstance shaft, PoseStack poseStack, float z, float wheelAngle) {
		shaft.setTransform(poseStack)
			.translate(-.5f, .25f, z)
			.center()
			.rotateTo(Direction.UP, Direction.SOUTH)
			.rotateYDegrees(wheelAngle)
			.uncenter()
			.setChanged();
	}

	private static void frame(TransformedInstance frame, PoseStack poseStack, boolean shown) {
		if (!shown) {
			frame.setZeroTransform().setChanged();
			return;
		}
		frame.setTransform(poseStack)
			.scale(1 - 1 / 512f)
			.setChanged();
	}

	private static void wheel(TransformedInstance wheel, PoseStack poseStack, int side,
		@Nullable JacobsBogey.Half half, float wheelAngle) {
		if (half != null && side != half.ownSide()) {
			wheel.setZeroTransform().setChanged();
			return;
		}
		float distance = half == null ? 1 : half.wheelDistance();
		wheel.setTransform(poseStack)
			.translate(0, 12 / 16f, side * distance)
			.rotateXDegrees(wheelAngle)
			.setChanged();
	}

	private List<TransformedInstance> instances() {
		return List.of(shaft1, shaft2, frame, joint, jointWide, wheelBehind, wheelAhead);
	}

	@Override
	public void hide() {
		instances().forEach(instance -> instance.setZeroTransform().setChanged());
	}

	@Override
	public void updateLight(int packedLight) {
		instances().forEach(instance -> instance.light(packedLight).setChanged());
	}

	@Override
	public void collectCrumblingInstances(Consumer<@Nullable Instance> consumer) {
		instances().forEach(consumer);
	}

	@Override
	public void delete() {
		instances().forEach(Instance::delete);
	}
}
