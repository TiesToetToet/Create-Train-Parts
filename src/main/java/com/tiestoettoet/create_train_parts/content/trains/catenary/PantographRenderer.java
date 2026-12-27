package com.tiestoettoet.create_train_parts.content.trains.catenary;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public class PantographRenderer extends SafeBlockEntityRenderer<PantographBlockEntity> {

	public PantographRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(PantographBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		Pantograph.render(Pantograph.yRot(be.getBlockState()), be.getAngle(partialTicks),
			Pantograph.isWooden(be.getBlockState()), Pantograph.width(be.getBlockState()), (partial, transform) -> {
			SuperByteBuffer sbb = CachedBuffers.partial(partial, be.getBlockState());
			transform.accept(sbb);
			sbb.light(light)
				.renderInto(ms, buffer.getBuffer(RenderType.cutout()));
		});
	}

}
