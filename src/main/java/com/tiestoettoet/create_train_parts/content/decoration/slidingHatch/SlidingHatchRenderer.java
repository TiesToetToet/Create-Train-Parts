package com.tiestoettoet.create_train_parts.content.decoration.slidingHatch;

import java.util.Map;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.content.contraptions.ContraptionWorld;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTType;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import com.tiestoettoet.create_train_parts.AllPartialModels;
import com.tiestoettoet.create_train_parts.foundation.block.copycat.CopycatMaterialBehaviour;
import com.tiestoettoet.create_train_parts.foundation.block.copycat.TrainPartCopycat;
import com.tiestoettoet.create_train_parts.foundation.render.CopycatTextures;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;

public class SlidingHatchRenderer extends SafeBlockEntityRenderer<SlidingHatchBlockEntity> {

	/** Connected textures of the panel, by material. Copycats copy the block's instead. */
	private static final Map<String, Supplier<CTSpriteShiftEntry>> SHIFTS = Map.of(
		"glass", () -> AllSpriteShifts.FRAMED_GLASS,
		"andesite", () -> AllSpriteShifts.ANDESITE_CASING,
		"brass", () -> AllSpriteShifts.BRASS_CASING,
		"copper", () -> AllSpriteShifts.COPPER_CASING,
		"train", () -> AllSpriteShifts.RAILWAY_CASING);

	@Override
	protected void renderSafe(SlidingHatchBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		if (!be.shouldRenderSpecial(be.getBlockState()))
			return;
		Level level = be.getLevel();
		if (level instanceof VirtualRenderWorld)
			return;

		BlockPos pos = be.getBlockPos();
		render(be.getBlockState(), pos, level, level, be.animation.getValue(partialTicks), buffer, ms, light, null,
			CopycatMaterialBehaviour.getMaterial(level, pos));
	}

	public static void renderInContraption(MovementContext context, VirtualRenderWorld renderWorld,
		ContraptionMatrices matrices, MultiBufferSource buffer) {
		if (!(context.temporaryData instanceof SlidingHatchMovementBehaviour.AnimationData data))
			return;
		float animation = data.animation.getValue(AnimationTickHolder.getPartialTicks(context.world));
		int light = LevelRenderer.getLightColor(renderWorld, context.localPos);
		render(context.state, context.localPos, context.contraption.getContraptionWorld(), renderWorld, animation,
			buffer, matrices.getModel(), light, matrices, CopycatMaterialBehaviour.readMaterial(context.blockEntityData));
	}

	/**
	 * How far the panel has moved at a point in its animation: first out of
	 * its block, then across, quickly at first and slowing down.
	 */
	static Vec3 offset(BlockState state, float animation) {
		float eased = animation * animation;
		float lift = SlidingHatchBlock.LIFT / 16f * Mth.clamp(eased / .25f, 0, 1);
		float travel = SlidingHatchBlock.TRAVEL / 16f * eased;
		Direction slide = state.getValue(SlidingHatchBlock.SLIDE);
		return Vec3.atLowerCornerOf(SlidingHatchBlock.outward(state).getNormal())
			.scale(lift)
			.add(Vec3.atLowerCornerOf(slide.getNormal())
				.scale(travel));
	}

	private static void render(BlockState state, BlockPos pos, Level world, Level renderWorld, float animation,
		MultiBufferSource buffer, PoseStack ms, int light, @Nullable ContraptionMatrices matrices,
		@Nullable BlockState material) {
		if (!(state.getBlock() instanceof SlidingHatchBlock))
			return;

		String type = BuiltInRegistries.BLOCK.getKey(state.getBlock())
			.getPath()
			.replace("_sliding_hatch", "");
		boolean copycat = state.getBlock() instanceof TrainPartCopycat;
		CopycatTextures.Faces copycatFaces = copycat ? CopycatTextures.faces(material, renderWorld, pos, state) : null;

		RenderType renderType = copycatFaces != null ? copycatFaces.renderType()
			: type.equals("glass") ? RenderType.tripwire() : RenderType.cutoutMipped();
		VertexConsumer vb = buffer.getBuffer(renderType);

		// The parts are modelled in the bottom of the block
		Vec3 offset = offset(state, animation);
		if (state.getValue(SlidingHatchBlock.HALF) == Half.TOP)
			offset = offset.add(0, 1 - SlidingHatchBlock.THICKNESS / 16f, 0);

		Supplier<CTSpriteShiftEntry> shiftSupplier = SHIFTS.get(type);
		CTSpriteShiftEntry shift = copycat || shiftSupplier == null ? null : shiftSupplier.get();
		ConnectedTextureBehaviour ct = shift == null ? null : new SlidingHatchCTBehaviour(shift);

		// The panel's own faces, joined up with the neighbours it opens with
		for (Direction face : new Direction[] { Direction.UP, Direction.DOWN }) {
			SuperByteBuffer part = part(type, face, state, copycatFaces);
			if (part == null)
				continue;
			if (ct != null) {
				CTType dataType = ct.getDataType(renderWorld, pos, state, face);
				if (dataType != null) {
					int index = dataType.getTextureIndex(
						ct.buildContext(renderWorld, pos, state, face, dataType.getContextRequirement()));
					part.shiftUVtoSheet(shift, (index % 8) / 8f, (index / 8) / 8f, 8);
				}
			}
			draw(part, world, matrices, ms, vb, offset, light);
		}

		// Edges, except towards a neighbour the panel continues into
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (SlidingHatchBlock.connects(world, pos, state, pos.relative(side)))
				continue;
			SuperByteBuffer part = part(type, side, state, copycatFaces);
			if (part != null)
				draw(part, world, matrices, ms, vb, offset, light);
		}
	}

	@Nullable
	private static SuperByteBuffer part(String type, Direction face, BlockState state,
		@Nullable CopycatTextures.Faces copycatFaces) {
		PartialModel model = AllPartialModels.SLIDING_HATCH.get(type + "_" + face.getSerializedName());
		if (model == null)
			return null;
		// Hatches never turn, so their parts are always drawn as modelled
		return CopycatTextures.partial(model, state, copycatFaces, Direction.NORTH);
	}

	private static void draw(SuperByteBuffer part, Level world, @Nullable ContraptionMatrices matrices, PoseStack ms,
		VertexConsumer vb, Vec3 offset, int light) {
		if (world instanceof ContraptionWorld && matrices != null) {
			part.transform(ms)
				.translate(offset.x, offset.y, offset.z)
				.light(light)
				.useLevelLight(world, matrices.getWorld())
				.renderInto(matrices.getViewProjection(), vb);
			return;
		}
		part.translate(offset.x, offset.y, offset.z)
			.light(light)
			.renderInto(ms, vb);
	}
}
