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
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.nbt.CompoundTag;

/**
 * Draws a Jacobs bogey with Flywheel, the same way {@link JacobsBogeyRenderer}
 * does without it.
 */
public class JacobsBogeyVisual implements BogeyVisual {

	/** The parts of a bogey on its own; joined bogeys hide them. */
	private final TransformedInstance single;
	private final TransformedInstance couplerAhead;
	private final TransformedInstance couplerBehind;
	private final TransformedInstance wheel;
	/** Both frames a joined pair may add; only the one in use is shown. */
	private final TransformedInstance joinedFrame;
	private final TransformedInstance joinedFrameWide;
	/** The third wheelset under the coupling of a wide pair. */
	private final TransformedInstance centreWheel;

	public JacobsBogeyVisual(VisualizationContext ctx, float partialTick, boolean inContraption) {
		single = create(ctx, AllPartialModels.JACOBS_BOGEY_SINGLE);
		couplerAhead = create(ctx, AllPartialModels.JACOBS_BOGEY_COUPLER_AHEAD);
		couplerBehind = create(ctx, AllPartialModels.JACOBS_BOGEY_COUPLER_BEHIND);
		wheel = create(ctx, AllPartialModels.JACOBS_BOGEY_WHEELS);
		joinedFrame = create(ctx, AllPartialModels.JACOBS_BOGEY_FRAME);
		joinedFrameWide = create(ctx, AllPartialModels.JACOBS_BOGEY_FRAME_WIDE);
		centreWheel = create(ctx, AllPartialModels.JACOBS_BOGEY_WHEELS);
	}

	private static TransformedInstance create(VisualizationContext ctx, PartialModel model) {
		return ctx.instancerProvider()
			.instancer(InstanceTypes.TRANSFORMED, SpecialModels.smoothLit(model))
			.createInstance();
	}

	@Override
	public void update(CompoundTag bogeyData, float wheelAngle, PoseStack poseStack) {
		JacobsBogey.Half half = JacobsBogey.read(bogeyData);

		List<PartialModel> singleParts = JacobsBogeyRenderer.singleParts(half, bogeyData);
		part(single, poseStack, singleParts.contains(AllPartialModels.JACOBS_BOGEY_SINGLE));
		part(couplerAhead, poseStack, singleParts.contains(AllPartialModels.JACOBS_BOGEY_COUPLER_AHEAD));
		part(couplerBehind, poseStack, singleParts.contains(AllPartialModels.JACOBS_BOGEY_COUPLER_BEHIND));
		wheel.setTransform(poseStack)
			.translate(0, 12 / 16f, 0)
			.rotateXDegrees(wheelAngle)
			.setChanged();

		PartialModel middle = JacobsBogeyRenderer.middle(half);
		JacobsBogey.Placement placement = half == null ? null : half.at(AnimationTickHolder.getPartialTicks());
		middle(joinedFrame, poseStack, placement, middle == AllPartialModels.JACOBS_BOGEY_FRAME);
		middle(joinedFrameWide, poseStack, placement, middle == AllPartialModels.JACOBS_BOGEY_FRAME_WIDE);
		middle(centreWheel, poseStack, placement, middle == AllPartialModels.JACOBS_BOGEY_FRAME_WIDE);
		if (middle == AllPartialModels.JACOBS_BOGEY_FRAME_WIDE)
			centreWheel.translate(0, 12 / 16f, 0)
				.rotateXDegrees(wheelAngle)
				.setChanged();
	}

	private static void part(TransformedInstance instance, PoseStack poseStack, boolean shown) {
		if (shown)
			instance.setTransform(poseStack).setChanged();
		else
			instance.setZeroTransform().setChanged();
	}

	private static void middle(TransformedInstance instance, PoseStack poseStack, @Nullable JacobsBogey.Placement placement,
		boolean shown) {
		if (!shown) {
			instance.setZeroTransform().setChanged();
			return;
		}
		instance.setTransform(poseStack)
			.translate(placement.lateral(), 0, placement.offset())
			.rotateYDegrees(placement.turn())
			.setChanged();
	}

	private List<TransformedInstance> instances() {
		return List.of(single, couplerAhead, couplerBehind, wheel, joinedFrame, joinedFrameWide, centreWheel);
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
