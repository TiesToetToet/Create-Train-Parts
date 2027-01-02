package com.tiestoettoet.create_train_parts.content.trains.turntable;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.math.Axis;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.createmod.catnip.render.SuperByteBuffer;
import com.simibubi.create.content.trains.track.ITrackBlock;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Draws what a turntable has lifted, turned as far as it has got. */
public class TrackTurntableRenderer extends SafeBlockEntityRenderer<TrackTurntableBlockEntity> {

	public TrackTurntableRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(TrackTurntableBlockEntity be, float partialTicks, PoseStack ms,
		MultiBufferSource buffer, int light, int overlay) {
		if (be.getLevel() == null)
			return;
		renderBearing(be, partialTicks, ms, buffer, light);
		BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
		// what it carries, also while it stands at an eighth turn
		if (!be.carried().isEmpty()) {
			ms.pushPose();
			turnAboutTrack(ms, be.getCarriedAngle(partialTicks));
			List<TrackTurntableBlockEntity.Piece> carried = new java.util.ArrayList<>(be.carried());
			// those standing in the world draw themselves
			carried.removeIf(piece -> be.standingPieces().contains(piece.offset()));
			renderPieces(be, carried, blocks, ms, buffer);
			ms.popPose();
		}
		if (!be.isTurning())
			return;
		ms.pushPose();
		turnAboutTrack(ms, be.getAngle(partialTicks));
		renderPieces(be, be.pieces(), blocks, ms, buffer);
		renderMarkers(be, ms, buffer);
		ms.popPose();
	}

	/** About the middle of the track block, clockwise seen from above. */
	private static void turnAboutTrack(PoseStack ms, float angle) {
		ms.translate(.5, 2, .5);
		ms.mulPose(Axis.YP.rotationDegrees(-angle));
	}

	private static void renderPieces(TrackTurntableBlockEntity be, List<TrackTurntableBlockEntity.Piece> pieces,
		BlockRenderDispatcher blocks, PoseStack ms, MultiBufferSource buffer) {
		// the lifted blocks as they stood, so connected textures join among them
		Map<BlockPos, BlockState> lifted = new HashMap<>();
		Map<BlockPos, BlockEntity> looks = new HashMap<>();
		for (TrackTurntableBlockEntity.Piece piece : pieces) {
			BlockPos from = be.trackCenter().offset(piece.offset());
			lifted.put(from, piece.state());
			BlockEntity look = be.lookOf(piece);
			if (look != null)
				looks.put(from, look);
		}
		LiftedBlocks world = new LiftedBlocks(be.getLevel(), lifted, looks);
		for (TrackTurntableBlockEntity.Piece piece : pieces) {
			ms.pushPose();
			ms.translate(piece.offset().getX() - .5, piece.offset().getY(), piece.offset().getZ() - .5);
			BlockPos from = be.trackCenter().offset(piece.offset());
			renderBlock(blocks, piece.state(), be.getLevel(), world, from, ms, buffer,
				LevelRenderer.getLightColor(be.getLevel(), from));
			ms.popPose();
		}
	}

	/** Its shaft below, turning with the shaft, and the bearing's top, turning with the track. */
	private static void renderBearing(TrackTurntableBlockEntity be, float partialTicks, PoseStack ms,
		MultiBufferSource buffer, int light) {
		BlockState state = be.getBlockState();
		SuperByteBuffer shaft = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, Direction.DOWN);
		KineticBlockEntityRenderer.standardKineticRotationTransform(shaft, be, light)
			.renderInto(ms, buffer.getBuffer(RenderType.solid()));
		CachedBuffers.partial(com.tiestoettoet.create_train_parts.AllPartialModels.TURNTABLE_TOP, state)
			// as the track: still turned at an eighth
			.rotateCentered((float) Math.toRadians(-be.getBearingAngle(partialTicks)), Direction.UP)
			.light(light)
			.renderInto(ms, buffer.getBuffer(RenderType.solid()));
	}

	/**
	 * Draws a lifted block tinted as where it was lifted from: grass and
	 * leaves take their biome's colour, which a block drawn on its own lacks.
	 */
	private static void renderBlock(BlockRenderDispatcher blocks, BlockState state, Level level,
		BlockAndTintGetter lifted, BlockPos from, PoseStack ms, MultiBufferSource buffer, int light) {
		if (state.getRenderShape() != RenderShape.MODEL) {
			blocks.renderSingleBlock(state, ms, buffer, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
			return;
		}
		BakedModel model = blocks.getBlockModel(state);
		// a copycat's material, as its block entity gives it
		BlockEntity look = lifted.getBlockEntity(from);
		ModelData data = model.getModelData(lifted, from, state, look == null ? ModelData.EMPTY : look.getModelData());
		int color = Minecraft.getInstance().getBlockColors().getColor(state, level, from, 0);
		float r = (color >> 16 & 255) / 255f, g = (color >> 8 & 255) / 255f, b = (color & 255) / 255f;
		for (RenderType type : model.getRenderTypes(state, RandomSource.create(42), data))
			blocks.getModelRenderer().renderModel(ms.last(),
				buffer.getBuffer(RenderTypeHelper.getEntityRenderType(type, false)), state, model, r, g, b, light,
				OverlayTexture.NO_OVERLAY, data, type);
	}

	/** The marks of the stations, signals and observers lifted with it, on the turning track. */
	private static void renderMarkers(TrackTurntableBlockEntity be, PoseStack ms, MultiBufferSource buffer) {
		if (be.markers().isEmpty())
			return;
		BlockPos center = be.trackCenter();
		Map<BlockPos, BlockState> lifted = new HashMap<>();
		for (TrackTurntableBlockEntity.Piece piece : be.pieces())
			lifted.put(center.offset(piece.offset()), piece.state());
		// the world as it was before the track was lifted
		BlockGetter before = new LiftedTrackGetter(be.getLevel(), lifted);
		for (TrackTurntableBlockEntity.Marker marker : be.markers()) {
			BlockPos pos = center.offset(marker.track());
			BlockState track = lifted.get(pos);
			if (track == null || !(track.getBlock() instanceof ITrackBlock trackBlock))
				continue;
			ms.pushPose();
			ms.translate(marker.track().getX() - .5, marker.track().getY(), marker.track().getZ() - .5);
			PartialModel partial = trackBlock.prepareTrackOverlay(TransformStack.of(ms), before, pos, track, null,
				marker.positive() ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE, marker.type());
			if (partial != null)
				CachedBuffers.partial(partial, track)
					.light(LevelRenderer.getLightColor(be.getLevel(), pos))
					.renderInto(ms, buffer.getBuffer(RenderType.cutoutMipped()));
			ms.popPose();
		}
	}

	private record LiftedTrackGetter(BlockGetter level, Map<BlockPos, BlockState> lifted) implements BlockGetter {

		@Override
		public BlockEntity getBlockEntity(BlockPos pos) {
			return lifted.containsKey(pos) ? null : level.getBlockEntity(pos);
		}

		@Override
		public BlockState getBlockState(BlockPos pos) {
			BlockState state = lifted.get(pos);
			return state != null ? state : level.getBlockState(pos);
		}

		@Override
		public FluidState getFluidState(BlockPos pos) {
			return getBlockState(pos).getFluidState();
		}

		@Override
		public int getHeight() {
			return level.getHeight();
		}

		@Override
		public int getMinBuildHeight() {
			return level.getMinBuildHeight();
		}

	}

	/**
	 * The lifted blocks where they stood and nothing else, with the world's
	 * light and tints: a lifted casing joins the casings lifted with it.
	 */
	private record LiftedBlocks(Level level, Map<BlockPos, BlockState> lifted, Map<BlockPos, BlockEntity> looks)
		implements BlockAndTintGetter {

		@Override
		public BlockEntity getBlockEntity(BlockPos pos) {
			return looks.get(pos);
		}

		@Override
		public BlockState getBlockState(BlockPos pos) {
			return lifted.getOrDefault(pos, Blocks.AIR.defaultBlockState());
		}

		@Override
		public FluidState getFluidState(BlockPos pos) {
			return getBlockState(pos).getFluidState();
		}

		@Override
		public int getHeight() {
			return level.getHeight();
		}

		@Override
		public int getMinBuildHeight() {
			return level.getMinBuildHeight();
		}

		@Override
		public float getShade(Direction direction, boolean shade) {
			return level.getShade(direction, shade);
		}

		@Override
		public LevelLightEngine getLightEngine() {
			return level.getLightEngine();
		}

		@Override
		public int getBlockTint(BlockPos pos, ColorResolver resolver) {
			return level.getBlockTint(pos, resolver);
		}

	}

	@Override
	public boolean shouldRenderOffScreen(TrackTurntableBlockEntity be) {
		return true;
	}

}
