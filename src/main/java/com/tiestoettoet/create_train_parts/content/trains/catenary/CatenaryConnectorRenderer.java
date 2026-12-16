package com.tiestoettoet.create_train_parts.content.trains.catenary;

import com.tiestoettoet.create_train_parts.compat.createaddition.CreateAdditionCompat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SmartBlockEntityRenderer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public class CatenaryConnectorRenderer extends SmartBlockEntityRenderer<CatenaryConnectorBlockEntity> {

	public CatenaryConnectorRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected void renderSafe(CatenaryConnectorBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		super.renderSafe(be, partialTicks, ms, buffer, light, overlay);
		for (Wire wire : be.node.ownWires())
			WireRenderer.render(be.getLevel(), be.getBlockPos(), wire, ms, buffer);
		CreateAdditionCompat.renderWires(be, partialTicks, ms, buffer, light, overlay);
	}

	@Override
	public boolean shouldRenderOffScreen(CatenaryConnectorBlockEntity be) {
		return true;
	}

	@Override
	public int getViewDistance() {
		return 128;
	}

}
