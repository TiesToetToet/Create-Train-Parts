package com.tiestoettoet.create_train_parts.foundation.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntityRenderer;
import com.tiestoettoet.create_train_parts.content.trains.entity.BellowRenderer;

import net.minecraft.client.renderer.MultiBufferSource;

/**
 * Draws the bellows along with the carriages they hang between. Shader packs
 * only pick up geometry drawn in one of the passes they know, such as this
 * one, and leave out anything drawn on its own after the particles.
 * <p>
 * Create's jar keeps this method's own name, only the vanilla bridge to it is
 * obfuscated, so it is not remapped.
 */
@Mixin(value = CarriageContraptionEntityRenderer.class, remap = false)
public class CarriageContraptionEntityRendererMixin {

	@Inject(
		method = "render(Lcom/simibubi/create/content/trains/entity/CarriageContraptionEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
		at = @At("TAIL"))
	private void create_train_parts$renderBellows(CarriageContraptionEntity entity, float yaw, float partialTicks,
		PoseStack ms, MultiBufferSource buffers, int overlay, CallbackInfo ci) {
		BellowRenderer.renderForCarriage(entity, partialTicks, ms, buffers, overlay);
	}
}
