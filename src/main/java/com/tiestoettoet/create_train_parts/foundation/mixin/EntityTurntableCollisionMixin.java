package com.tiestoettoet.create_train_parts.foundation.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.tiestoettoet.create_train_parts.content.trains.turntable.TurntableColliders;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Lets entities collide with the blocks a track turntable carries, see {@link TurntableColliders}. */
@Mixin(Entity.class)
public abstract class EntityTurntableCollisionMixin {

	@ModifyExpressionValue(method = "collide", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/Level;getEntityCollisions(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
	private List<VoxelShape> createTrainParts$turntableCollisions(List<VoxelShape> shapes,
		@Local(argsOnly = true) Vec3 movement) {
		Entity self = (Entity) (Object) this;
		AABB reach = self.getBoundingBox().expandTowards(movement);
		return TurntableColliders.addTo(shapes, self, reach);
	}

}
