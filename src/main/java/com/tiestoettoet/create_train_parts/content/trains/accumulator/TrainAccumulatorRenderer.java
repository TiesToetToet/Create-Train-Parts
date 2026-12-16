package com.tiestoettoet.create_train_parts.content.trains.accumulator;

import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import com.tiestoettoet.create_train_parts.CreateTrainParts;
import com.tiestoettoet.create_train_parts.infrastructure.config.CTPServerConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

/**
 * Draws the blue charge bar (8x8) through the accumulator's windows. A stack
 * fills like one tank: the bar rises from the bottom lid to the top lid of the
 * whole stack, as high as the stack is charged. The textures are 8 wide: the
 * whole width wraps one side, and the cap texture is 8x8.
 */
public class TrainAccumulatorRenderer extends SafeBlockEntityRenderer<TrainAccumulatorBlockEntity> {

	private static final float MIN = 4 / 16f, MAX = 12 / 16f;
	/** Thickness of the lids at the bottom and top of a stack, in pixels. */
	private static final int LID = 2;

	public TrainAccumulatorRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(TrainAccumulatorBlockEntity be, float partialTicks, PoseStack ms,
		MultiBufferSource buffer, int light, int overlay) {
		Level level = be.getLevel();
		if (level == null)
			return;

		// on a train, the movement behaviour draws the bar from the train's battery instead
		if (level instanceof VirtualRenderWorld)
			return;
		List<TrainAccumulatorBlockEntity> parts = TrainAccumulatorBlockEntity.stack(level, be.getBlockPos());
		long stored = 0, capacity = 0;
		for (TrainAccumulatorBlockEntity part : parts) {
			stored += part.energy.getEnergyStored();
			capacity += part.energy.getMaxEnergyStored();
		}
		if (capacity > 0)
			renderBar(ms, buffer, parts.indexOf(be), parts.size(), (float) stored / capacity);
	}

	/**
	 * Draws an accumulator's bar on a train. The train pools its accumulators, so
	 * every stack shows the train's charge, as the HUD does; until the client
	 * hears about it, the charge the stack held when the train was assembled.
	 */
	public static void renderInContraption(MovementContext context, ContraptionMatrices matrices, MultiBufferSource buffer) {
		Map<BlockPos, StructureBlockInfo> blocks = context.contraption.getBlocks();
		BlockPos bottom = context.localPos;
		while (isAccumulator(blocks.get(bottom.below())))
			bottom = bottom.below();
		int count = 0, index = 0;
		long stored = 0;
		for (BlockPos pos = bottom; isAccumulator(blocks.get(pos)); pos = pos.above()) {
			if (pos.equals(context.localPos))
				index = count;
			StructureBlockInfo info = blocks.get(pos);
			if (info.nbt() != null)
				stored += info.nbt().getInt("Energy");
			count++;
		}
		float fraction = (float) stored / ((long) count * CTPServerConfig.orDefault(CTPServerConfig.ACCUMULATOR_CAPACITY));
		if (context.contraption.entity instanceof CarriageContraptionEntity cce && cce.trainId != null) {
			TrainBatteryPacket battery = TrainBatteryClient.get(cce.trainId);
			if (battery != null && battery.capacity() > 0)
				fraction = (float) battery.energy() / battery.capacity();
		}

		// the model matrix places the block within the train; the view projection places the train
		PoseStack ms = matrices.getViewProjection();
		ms.pushPose();
		ms.last().pose().mul(matrices.getModel().last().pose());
		ms.last().normal().mul(matrices.getModel().last().normal());
		renderBar(ms, buffer, index, count, fraction);
		ms.popPose();
	}

	private static boolean isAccumulator(StructureBlockInfo info) {
		return info != null && info.state().getBlock() instanceof TrainAccumulatorBlock;
	}

	/** The part of a stack's bar inside block {@code index} of {@code count}, filled to {@code fraction}. */
	private static void renderBar(PoseStack ms, MultiBufferSource buffer, int index, int count, float fraction) {
		if (index < 0 || count <= 0 || fraction <= 0)
			return;
		float inside = 16 * count - 2 * LID;
		float fillTop = LID + inside * Mth.clamp(fraction, 0, 1);
		float from = Math.max(LID, 16 * index) - 16 * index;
		float to = Math.min(fillTop, 16 * index + 16) - 16 * index;
		if (to <= from)
			return;

		var atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
		TextureAtlasSprite sprite = atlas.apply(CreateTrainParts.asResource("block/accumulator/charge"));
		TextureAtlasSprite cap = atlas.apply(CreateTrainParts.asResource("block/accumulator/charge_top"));
		VertexConsumer vc = buffer.getBuffer(RenderType.cutout());
		PoseStack.Pose pose = ms.last();
		float y0 = from / 16, y1 = to / 16;
		float u0 = sprite.getU0(), u1 = sprite.getU1();
		// on 1.20.1 a sprite's V is in pixels, 0 to 16
		float v0 = sprite.getV(16 * (1 - y1)), v1 = sprite.getV(16 * (1 - y0));
		int glow = LightTexture.FULL_BRIGHT;

		// north, south, west, east
		quad(vc, pose, MAX, y0, MIN, MIN, y0, MIN, MIN, y1, MIN, MAX, y1, MIN, u0, u1, v0, v1, glow, 0, 0, -1);
		quad(vc, pose, MIN, y0, MAX, MAX, y0, MAX, MAX, y1, MAX, MIN, y1, MAX, u0, u1, v0, v1, glow, 0, 0, 1);
		quad(vc, pose, MIN, y0, MIN, MIN, y0, MAX, MIN, y1, MAX, MIN, y1, MIN, u0, u1, v0, v1, glow, -1, 0, 0);
		quad(vc, pose, MAX, y0, MAX, MAX, y0, MIN, MAX, y1, MIN, MAX, y1, MAX, u0, u1, v0, v1, glow, 1, 0, 0);
		// top and bottom
		float cu0 = cap.getU0(), cu1 = cap.getU1(), cv0 = cap.getV0(), cv1 = cap.getV1();
		quad(vc, pose, MIN, y1, MAX, MAX, y1, MAX, MAX, y1, MIN, MIN, y1, MIN, cu0, cu1, cv0, cv1, glow, 0, 1, 0);
		quad(vc, pose, MIN, y0, MIN, MAX, y0, MIN, MAX, y0, MAX, MIN, y0, MAX, cu0, cu1, cv0, cv1, glow, 0, -1, 0);
	}

	/** One quad, corners counter-clockwise seen from outside: bottom-left, bottom-right, top-right, top-left. */
	private static void quad(VertexConsumer vc, PoseStack.Pose pose,
		float x0, float y0, float z0, float x1, float y1, float z1,
		float x2, float y2, float z2, float x3, float y3, float z3,
		float u0, float u1, float v0, float v1, int light, float nx, float ny, float nz) {
		vertex(vc, pose, x0, y0, z0, u0, v1, light, nx, ny, nz);
		vertex(vc, pose, x1, y1, z1, u1, v1, light, nx, ny, nz);
		vertex(vc, pose, x2, y2, z2, u1, v0, light, nx, ny, nz);
		vertex(vc, pose, x3, y3, z3, u0, v0, light, nx, ny, nz);
	}

	private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z,
		float u, float v, int light, float nx, float ny, float nz) {
		vc.vertex(pose.pose(), x, y, z)
			.color(255, 255, 255, 255)
			.uv(u, v)
			.uv2(light)
			.normal(pose.normal(), nx, ny, nz)
			.endVertex();
	}

}
