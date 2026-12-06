package com.tiestoettoet.create_train_parts.content.trains.bogey;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.trains.bogey.BogeyRenderer;
import com.tiestoettoet.create_train_parts.AllPartialModels;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import javax.annotation.Nullable;

import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;

/**
 * Draws a Jacobs bogey without Flywheel. On its own it is a single axle bogey;
 * a joined pair keeps only the wheelsets and draws one frame under the coupling.
 */
public class JacobsBogeyRenderer implements BogeyRenderer {

	@Override
	public void render(CompoundTag bogeyData, float wheelAngle, float partialTick, PoseStack poseStack,
		MultiBufferSource bufferSource, int light, int overlay, boolean inContraption) {
		JacobsBogey.Half half = JacobsBogey.read(bogeyData);
		VertexConsumer buffer = bufferSource.getBuffer(RenderType.cutoutMipped());

		for (PartialModel part : singleParts(half, bogeyData))
			CachedBuffers.partial(part, Blocks.AIR.defaultBlockState())
				.light(light)
				.overlay(overlay)
				.renderInto(poseStack, buffer);

		CachedBuffers.partial(AllPartialModels.JACOBS_BOGEY_WHEELS, Blocks.AIR.defaultBlockState())
			.translate(0, 12 / 16f, 0)
			.rotateXDegrees(wheelAngle)
			.light(light)
			.overlay(overlay)
			.renderInto(poseStack, buffer);

		PartialModel middle = middle(half);
		if (middle == null)
			return;
		poseStack.pushPose();
		JacobsBogey.Placement placement = half.at(partialTick);
		poseStack.translate(placement.lateral(), 0, placement.offset());
		poseStack.mulPose(Axis.YP.rotationDegrees(placement.turn()));
		CachedBuffers.partial(middle, Blocks.AIR.defaultBlockState())
			.light(light)
			.overlay(overlay)
			.renderInto(poseStack, buffer);
		// The wide frame carries a third wheelset, right under the coupling
		if (half.wide())
			CachedBuffers.partial(AllPartialModels.JACOBS_BOGEY_WHEELS, Blocks.AIR.defaultBlockState())
				.translate(0, 12 / 16f, 0)
				.rotateXDegrees(wheelAngle)
				.light(light)
				.overlay(overlay)
				.renderInto(poseStack, buffer);
		poseStack.popPose();
	}

	/**
	 * What a bogey on its own draws around its wheelset: its frame and a
	 * coupler on each end that is coupled. A joined bogey only keeps its
	 * wheelset, as the joined frame brings the couplers to the carriages.
	 */
	static List<PartialModel> singleParts(@Nullable JacobsBogey.Half half, CompoundTag bogeyData) {
		if (half != null)
			return List.of();
		JacobsBogey.Couplings couplings = JacobsBogey.readCouplings(bogeyData);
		List<PartialModel> parts = new ArrayList<>(3);
		parts.add(AllPartialModels.JACOBS_BOGEY_SINGLE);
		if (couplings.ahead())
			parts.add(AllPartialModels.JACOBS_BOGEY_COUPLER_AHEAD);
		if (couplings.behind())
			parts.add(AllPartialModels.JACOBS_BOGEY_COUPLER_BEHIND);
		return parts;
	}

	/**
	 * The middle part this bogey draws under the coupling: none on its own,
	 * and only one of a joined pair draws it, sized for how far apart the
	 * carriages are.
	 */
	@Nullable
	static PartialModel middle(@Nullable JacobsBogey.Half half) {
		if (half == null || !half.drawFrame())
			return null;
		return half.wide() ? AllPartialModels.JACOBS_BOGEY_FRAME_WIDE : AllPartialModels.JACOBS_BOGEY_FRAME;
	}
}
