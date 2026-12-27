package com.tiestoettoet.create_train_parts.foundation.mixin.compat.sable;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.tiestoettoet.create_train_parts.compat.sable.SableBellowConnections;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Lets Sable reach the bellows of an entity standing in the passage between
 * two carriages, see {@link SableBellowConnections#startEntityCollision}.
 */
@Mixin(targets = "dev.ryanhcode.sable.sublevel.entity_collision.SubLevelEntityCollision", remap = false)
public class SubLevelEntityCollisionMixin {

	@Inject(method = "collide", at = @At("HEAD"))
	private static void createTrainParts$start(Entity entity, Vec3 collisionMotion, Vec3 velocityMotion,
		@Coerce Object sink, CallbackInfoReturnable<Object> cir) {
		SableBellowConnections.startEntityCollision(entity);
	}

	@ModifyArg(method = "collide", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/core/BlockPos;betweenClosed(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Ljava/lang/Iterable;"),
		index = 0)
	private static BlockPos createTrainParts$widenMin(BlockPos min) {
		return SableBellowConnections.widenCollisionCorner(min, false);
	}

	@ModifyArg(method = "collide", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/core/BlockPos;betweenClosed(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Ljava/lang/Iterable;"),
		index = 1)
	private static BlockPos createTrainParts$widenMax(BlockPos max) {
		return SableBellowConnections.widenCollisionCorner(max, true);
	}
}
