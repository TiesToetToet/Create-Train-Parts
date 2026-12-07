package com.tiestoettoet.create_train_parts.content.trains.speedSign;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.trains.track.ITrackBlock;
import com.simibubi.create.content.trains.track.TrackTargetingBehaviour;
import com.simibubi.create.content.trains.track.TrackTargetingBehaviour.RenderedTrackOverlayType;
import com.simibubi.create.foundation.blockEntity.renderer.SmartBlockEntityRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

public class SpeedSignRenderer extends SmartBlockEntityRenderer<SpeedSignBlockEntity> {

	public SpeedSignRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected void renderSafe(SpeedSignBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		super.renderSafe(be, partialTicks, ms, buffer, light, overlay);
		renderNumber(be, ms, buffer, light);
		renderTrackOverlay(be, ms, buffer, light, overlay);
	}

	private void renderNumber(SpeedSignBlockEntity be, PoseStack ms, MultiBufferSource buffer, int light) {
		Direction facing = be.getBlockState().getValue(SpeedSignBlock.FACING);
		int limit = be.getLimit();
		String text = limit == 0 ? "END" : String.valueOf(limit);
		Font font = Minecraft.getInstance().font;
		float width = font.width(text);

		// at most 5 pixels tall, and no wider than the board
		float scale = Math.min(5f / 16 / 7, 8.5f / 16 / width);

		ms.pushPose();
		ms.translate(.5, 10 / 16f, .5);
		ms.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
		ms.translate(0, 0, (8 - SpeedSignBlock.boardFront(be.getBlockState())) / 16 + .01);
		ms.scale(scale, -scale, scale);
		font.drawInBatch(text, -width / 2, -3.5f, 0xFF111111, false, ms.last().pose(), buffer,
			Font.DisplayMode.POLYGON_OFFSET, 0, light);
		ms.popPose();
	}

	private void renderTrackOverlay(SpeedSignBlockEntity be, PoseStack ms, MultiBufferSource buffer, int light,
		int overlay) {
		TrackTargetingBehaviour<SpeedSignPoint> target = be.edgePoint;
		BlockPos targetPosition = target.getGlobalPosition();
		Level level = be.getLevel();
		if (!(level.getBlockState(targetPosition).getBlock() instanceof ITrackBlock))
			return;

		BlockPos pos = be.getBlockPos();
		ms.pushPose();
		ms.translate(targetPosition.getX() - pos.getX(), targetPosition.getY() - pos.getY(),
			targetPosition.getZ() - pos.getZ());
		TrackTargetingBehaviour.render(level, targetPosition, target.getTargetDirection(), target.getTargetBezier(), ms,
			buffer, light, overlay, RenderedTrackOverlayType.SIGNAL, 1);
		ms.popPose();
	}

	@Override
	public boolean shouldRenderOffScreen(SpeedSignBlockEntity be) {
		return true;
	}

}
