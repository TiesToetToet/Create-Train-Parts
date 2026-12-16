package com.tiestoettoet.create_train_parts.content.trains.catenary;

import com.tiestoettoet.create_train_parts.compat.createaddition.CreateAdditionCompat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import com.tiestoettoet.create_train_parts.AllPartialModels;

import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

import org.joml.Vector3f;
import net.minecraft.world.level.block.state.BlockState;

/** Spins the generator's cogwheels with the shaft. */
public class CatenaryGeneratorRenderer extends SafeBlockEntityRenderer<CatenaryGeneratorBlockEntity> {

	/** The cogwheels turn about this height in the model, in pixels. */
	private static final float AXLE_Y = 8;

	public CatenaryGeneratorRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(CatenaryGeneratorBlockEntity be, float partialTicks, PoseStack ms,
		MultiBufferSource buffer, int light, int overlay) {
		CreateAdditionCompat.renderWires(be, partialTicks, ms, buffer, light, overlay);
		BlockState state = be.getBlockState();
		Direction facing = state.getValue(CatenaryGeneratorBlock.HORIZONTAL_FACING);
		float angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), facing.getAxis());
		float yRot = AngleHelper.horizontalAngle(facing) + 180;
		// the model's axle runs along +z; spin backwards where turning the model points it against the world axis
		Vector3f axle = new Vector3f(0, 0, 1).rotateY(yRot * Mth.DEG_TO_RAD);
		if (axle.x + axle.z < 0)
			angle = -angle;

		CachedBuffers.partial(AllPartialModels.CATENARY_GENERATOR_COGWHEELS, state)
			.center()
			.rotateYDegrees(yRot)
			.uncenter()
			.translate(.5f, AXLE_Y / 16, .5f)
			.rotateZ(angle)
			.translate(-.5f, -AXLE_Y / 16, -.5f)
			.light(light)
			.renderInto(ms, buffer.getBuffer(RenderType.cutoutMipped()));
	}

	/** Crafts & Additions wires reach past the block. */
	@Override
	public boolean shouldRenderOffScreen(CatenaryGeneratorBlockEntity be) {
		return true;
	}

}
