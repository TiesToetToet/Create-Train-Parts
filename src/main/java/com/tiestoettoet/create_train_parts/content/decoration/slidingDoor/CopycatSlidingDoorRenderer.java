package com.tiestoettoet.create_train_parts.content.decoration.slidingDoor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import com.tiestoettoet.create_train_parts.AllPartialModels;
import com.tiestoettoet.create_train_parts.foundation.render.CopycatTextures;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.data.Iterate;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.core.BlockPos;

import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the copycat doors while they open and close, the same way Create draws
 * its own, with the copied block on the frame.
 */
public class CopycatSlidingDoorRenderer extends SafeBlockEntityRenderer<CopycatSlidingDoorBlockEntity> {

	@Nullable
	private static CopycatTextures.Faces faces(CopycatSlidingDoorBlockEntity be, @Nullable BlockState material,
		DoubleBlockHalf half) {
		BlockState halfMaterial = material == null ? null : CopycatSlidingDoorBlock.forHalf(material, half);
		BlockPos pos = half == DoubleBlockHalf.UPPER ? be.getBlockPos().above() : be.getBlockPos();
		return CopycatTextures.faces(halfMaterial, be.getLevel(), pos, be.getBlockState().setValue(DoorBlock.HALF, half));
	}

	private static RenderType renderType(@Nullable CopycatTextures.Faces faces) {
		return faces == null ? RenderType.cutoutMipped() : CopycatTextures.withWindows(faces.renderType());
	}

	@Override
	protected void renderSafe(CopycatSlidingDoorBlockEntity be, float partialTicks, PoseStack ms,
		MultiBufferSource buffer, int light, int overlay) {
		BlockState state = be.getBlockState();
		if (!(state.getBlock() instanceof CopycatSlidingDoorBlock door) || !be.isAnimated())
			return;

		Direction facing = state.getValue(DoorBlock.FACING);
		Direction movementDirection = facing.getClockWise();
		boolean flip = state.getValue(DoorBlock.HINGE) == DoorHingeSide.RIGHT;
		if (!flip)
			movementDirection = movementDirection.getOpposite();

		float value = be.getAnimation().getValue(partialTicks);
		float value2 = Mth.clamp(value * 10, 0, 1);

		// Each half has its own material, and of a copied door shows its own half
		CopycatTextures.Faces lowerFaces = faces(be, be.getMaterial(DoubleBlockHalf.LOWER), DoubleBlockHalf.LOWER);
		CopycatTextures.Faces upperFaces = faces(be, be.getMaterial(DoubleBlockHalf.UPPER), DoubleBlockHalf.UPPER);
		VertexConsumer lowerVb = buffer.getBuffer(renderType(lowerFaces));
		VertexConsumer upperVb = buffer.getBuffer(renderType(upperFaces));

		String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
		// The parts are modelled as a door facing east, which is turned a
		// quarter anticlockwise from the north the retexturing counts from.
		Direction modelFacing = facing.getCounterClockWise();
		float angle = Mth.DEG_TO_RAD * AngleHelper.horizontalAngle(facing.getClockWise());
		Vec3 outward = Vec3.atLowerCornerOf(facing.getNormal()).scale(value2 / 32f);

		if (door.isFoldingDoor()) {
			for (boolean left : Iterate.trueAndFalse)
				for (boolean lower : Iterate.trueAndFalse) {
					PartialModel model = AllPartialModels.COPYCAT_DOOR_FOLDS.get(
						id + (left ^ flip ? "_left" : "_right") + (lower ? "_bottom" : "_top"));
					if (model == null)
						continue;
					SuperByteBuffer partial =
						CopycatTextures.partial(model, state, lower ? lowerFaces : upperFaces, modelFacing);
					float f = flip ? -1 : 1;

					partial.translate(0, -1 / 512f, 0)
						.translate(outward);
					partial.rotateCentered(angle, Direction.UP);

					if (flip)
						partial.translate(0, 0, 1);
					partial.rotateYDegrees(91 * f * value * value);

					if (!left)
						partial.translate(0, 0, f / 2f)
							.rotateYDegrees(-181 * f * value * value);

					if (flip)
						partial.translate(0, 0, -1 / 2f);

					partial.light(light)
						.renderInto(ms, lower ? lowerVb : upperVb);
				}
			return;
		}

		Vec3 offset = Vec3.atLowerCornerOf(movementDirection.getNormal())
			.scale(value * value * 13 / 16f)
			.add(outward);
		for (boolean lower : Iterate.trueAndFalse) {
			PartialModel model = AllPartialModels.COPYCAT_DOOR_HALVES.get(id + (lower ? "_bottom" : "_top"));
			if (model == null)
				continue;
			CopycatTextures.partial(model, state, lower ? lowerFaces : upperFaces, modelFacing)
				.translate(0, lower ? 0 : 1 - 1 / 512f, 0)
				.translate(offset)
				.rotateCentered(angle, Direction.UP)
				.light(light)
				.renderInto(ms, lower ? lowerVb : upperVb);
		}
	}
}
