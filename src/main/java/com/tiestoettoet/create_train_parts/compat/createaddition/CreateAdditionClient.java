package com.tiestoettoet.create_train_parts.compat.createaddition;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mrh0.createaddition.energy.IWireNode;
import com.mrh0.createaddition.rendering.WireNodeRenderer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Draws Crafts & Additions wires on our blocks with that mod's own renderer. */
final class CreateAdditionClient {

	private static WireNodeRenderer<BlockEntity> renderer;

	private CreateAdditionClient() {}

	static void renderWires(BlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light,
		int overlay) {
		if (!(be instanceof IWireNode))
			return;
		if (renderer == null)
			renderer = new WireNodeRenderer<>(null);
		renderer.render(be, partialTicks, ms, buffer, light, overlay);
	}

}
