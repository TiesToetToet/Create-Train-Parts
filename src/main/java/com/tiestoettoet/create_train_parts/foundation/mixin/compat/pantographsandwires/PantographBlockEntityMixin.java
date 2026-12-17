package com.tiestoettoet.create_train_parts.foundation.mixin.compat.pantographsandwires;

import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.tiestoettoet.create_train_parts.content.trains.catenary.ClientCatenary;

import net.minecraft.world.phys.Vec3;

/**
 * Lets the pantographs of Create: Pantographs & Wires reach up to our live
 * wires as to its own. They only show it: its pantographs power nothing.
 */
@Pseudo
@Mixin(targets = "de.mrjulsen.paw.blockentity.PantographBlockEntity", remap = false)
public class PantographBlockEntityMixin {

	/** Half its head's width, and the highest it reaches. */
	private static final double REACH = 1.25;
	private static final double MAX_RISE = 3.6;
	/** How far below its folded head a wire still counts as touching it. */
	private static final double BELOW = .5;

	@Inject(method = "calculateWireContact", at = @At("RETURN"), cancellable = true)
	private void create_train_parts$reachOurWire(Vector3d worldPosition, Vector3d upVec, Vector3d rightVec,
		CallbackInfoReturnable<Double> cir) {
		// on a moving train it sits in the contraption's stand-in world, so look in the player's
		double rise = ClientCatenary.liveWireRise(
			new Vec3(worldPosition.x, worldPosition.y - BELOW, worldPosition.z), REACH, MAX_RISE + BELOW);
		// a wire resting on the folded head, or just under it, touches it too
		if (!Double.isNaN(rise))
			rise = Math.max(0, rise - BELOW);
		double own = cir.getReturnValueD();
		if (!Double.isNaN(rise) && (own < 0 || rise < own))
			cir.setReturnValue(rise);
	}

}
