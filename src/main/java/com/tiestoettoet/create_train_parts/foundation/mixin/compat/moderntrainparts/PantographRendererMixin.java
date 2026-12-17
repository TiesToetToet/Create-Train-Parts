package com.tiestoettoet.create_train_parts.foundation.mixin.compat.moderntrainparts;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import com.tiestoettoet.create_train_parts.content.trains.catenary.ClientCatenary;

import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Stops a raised Modern Train Parts pantograph at our wire, as ours do. Its
 * head always rises the same height, to touch its own wires two blocks up;
 * under a lower wire of ours it would go right through it. Only the drawing
 * changes: the pantograph still counts as fully raised. Works on Create
 * trains and for placed ones alike.
 */
@Pseudo
@Mixin(targets = "com.dugkse.moderntrainparts.content.pantograph.PantographRenderer", remap = false)
public class PantographRendererMixin {

	/** Its head's top above the floor, folded, and how much it rises when raised. */
	private static final double FOLDED_TOP = .75, RISE = 1.25;
	/** How far sideways its head reaches, and the highest wire it touches. */
	private static final double REACH = 1, MAX_RISE = 2.5;

	/** The pantograph being drawn on a train, while it is. */
	private static MovementContext create_train_parts$drawing;
	/** The placed pantograph being drawn, while it is. */
	private static BlockEntity create_train_parts$drawingPlaced;

	@Inject(method = "renderSafe", at = @At("HEAD"))
	private void create_train_parts$startPlaced(@Coerce BlockEntity be, float partialTicks, PoseStack ms,
		MultiBufferSource buffer, int light, int overlay, CallbackInfo ci) {
		create_train_parts$drawingPlaced = be;
	}

	@Inject(method = "renderSafe", at = @At("RETURN"))
	private void create_train_parts$endPlaced(@Coerce BlockEntity be, float partialTicks, PoseStack ms,
		MultiBufferSource buffer, int light, int overlay, CallbackInfo ci) {
		create_train_parts$drawingPlaced = null;
	}

	@Inject(method = "renderInContraption", at = @At("HEAD"))
	private static void create_train_parts$start(LerpedFloat animation, MovementContext context,
		VirtualRenderWorld renderWorld, ContraptionMatrices matrices, MultiBufferSource buffer, CallbackInfo ci) {
		create_train_parts$drawing = context;
	}

	@Inject(method = "renderInContraption", at = @At("RETURN"))
	private static void create_train_parts$end(LerpedFloat animation, MovementContext context,
		VirtualRenderWorld renderWorld, ContraptionMatrices matrices, MultiBufferSource buffer, CallbackInfo ci) {
		create_train_parts$drawing = null;
	}

	/** Raises the head no higher than the wire: t is its progress, eased by a half cosine. */
	@ModifyVariable(method = "renderStatic", at = @At("HEAD"), argsOnly = true)
	private static float create_train_parts$stopAtWire(float t) {
		if (t <= 0)
			return t;
		double rise;
		MovementContext context = create_train_parts$drawing;
		BlockEntity placed = create_train_parts$drawingPlaced;
		if (context != null && context.position != null && context.world != null)
			rise = ClientCatenary.liveWireRise(context.world, context.position.subtract(0, .5, 0), REACH, MAX_RISE);
		else if (placed != null)
			rise = ClientCatenary.liveWireRise(Vec3.atBottomCenterOf(placed.getBlockPos()), REACH, MAX_RISE);
		else
			return t;
		if (Double.isNaN(rise))
			return t;
		double wanted = Math.max(0, Math.min(1, (rise - FOLDED_TOP) / RISE));
		double eased = (1 - Math.cos(t * Math.PI)) / 2;
		if (eased <= wanted)
			return t;
		return (float) (Math.acos(1 - 2 * wanted) / Math.PI);
	}

}
