package com.tiestoettoet.create_train_parts.content.trains.bogey;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.content.trains.bogey.BogeyRenderer;
import com.tiestoettoet.create_train_parts.AllPartialModels;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import javax.annotation.Nullable;

import net.createmod.catnip.data.Iterate;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;

/**
 * Draws a Jacobs bogey without Flywheel, laid out like Create's small bogey.
 */
public class JacobsBogeyRenderer implements BogeyRenderer {

	@Override
	public void render(CompoundTag bogeyData, float wheelAngle, float partialTick, PoseStack poseStack,
		MultiBufferSource bufferSource, int light, int overlay, boolean inContraption) {
		JacobsBogey.Half half = JacobsBogey.read(bogeyData);
		VertexConsumer buffer = bufferSource.getBuffer(RenderType.cutoutMipped());

		poseStack.pushPose();
		if (half != null)
			poseStack.translate(0, 0, half.offset());

		// On its own it is a regular small bogey
		if (half == null) {
			SuperByteBuffer shaft = CachedBuffers.block(AllBlocks.SHAFT.getDefaultState()
				.setValue(ShaftBlock.AXIS, Direction.Axis.Z));
			for (int i : Iterate.zeroAndOne)
				shaft.translate(-.5f, .25f, i * -1)
					.center()
					.rotateZDegrees(wheelAngle)
					.uncenter()
					.light(light)
					.overlay(overlay)
					.renderInto(poseStack, buffer);
		}

		if (half == null || half.drawFrame())
			CachedBuffers.partial(frame(half), Blocks.AIR.defaultBlockState())
				.scale(1 - 1 / 512f)
				.light(light)
				.overlay(overlay)
				.renderInto(poseStack, buffer);

		SuperByteBuffer wheels = CachedBuffers.partial(AllPartialModels.JACOBS_BOGEY_WHEELS,
			Blocks.AIR.defaultBlockState());
		float distance = half == null ? 1 : half.wheelDistance();
		for (int side : Iterate.positiveAndNegative) {
			if (half != null && side != half.ownSide())
				continue;
			wheels.translate(0, 12 / 16f, side * distance)
				.rotateXDegrees(wheelAngle)
				.light(light)
				.overlay(overlay)
				.renderInto(poseStack, buffer);
		}

		poseStack.popPose();
	}

	/**
	 * The frame a bogey draws: its own when standing alone, otherwise the
	 * shared joint frame for how far apart the carriages are.
	 */
	static PartialModel frame(@Nullable JacobsBogey.Half half) {
		if (half == null)
			return AllPartialModels.JACOBS_BOGEY_FRAME;
		return half.wide() ? AllPartialModels.JACOBS_BOGEY_JOINT_WIDE : AllPartialModels.JACOBS_BOGEY_JOINT;
	}
}
