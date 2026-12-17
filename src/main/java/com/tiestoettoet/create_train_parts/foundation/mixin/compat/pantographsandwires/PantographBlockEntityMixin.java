package com.tiestoettoet.create_train_parts.foundation.mixin.compat.pantographsandwires;

import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.tiestoettoet.create_train_parts.content.trains.catenary.ClientCatenary;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Lets the pantographs of Create: Pantographs & Wires reach up to our live
 * wires as to its own. They only show it: its pantographs power nothing.
 */
@Mixin(targets = "de.mrjulsen.paw.blockentity.PantographBlockEntity", remap = false)
public class PantographBlockEntityMixin {

	/** Half its head's width, and the highest it reaches. */
	private static final double REACH = 1.25;
	private static final double MAX_RISE = 3.6;

	@Inject(method = "calculateWireContact", at = @At("RETURN"), cancellable = true)
	private void create_train_parts$reachOurWire(Vector3d worldPosition, Vector3d upVec, Vector3d rightVec,
		CallbackInfoReturnable<Double> cir) {
		BlockEntity self = (BlockEntity) (Object) this;
		double rise = ClientCatenary.liveWireRise(self.getLevel(),
			new Vec3(worldPosition.x, worldPosition.y, worldPosition.z), REACH, MAX_RISE);
		double own = cir.getReturnValueD();
		if (!Double.isNaN(rise) && (own < 0 || rise < own))
			cir.setReturnValue(rise);
	}

}
