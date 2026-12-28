package com.tiestoettoet.create_train_parts.foundation.mixin.compat.loconautics;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.drive.SableTrainDriver;
import com.tiestoettoet.create_train_parts.compat.sable.SableTurntableRide;

import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;

/**
 * Loconautics drives each car of its physics trains before and after every
 * physics step. Not a car a track turntable holds out of physics: it is
 * turned there, as it stands.
 */
@Mixin(value = SableTrainDriver.class, remap = false)
public abstract class SableTrainDriverTurntableMixin {

	@Inject(method = { "lambda$onPhysicsTick$0", "lambda$onPostPhysicsTick$1" }, at = @At("HEAD"),
		cancellable = true, require = 0)
	private static void createTrainParts$heldByTurntable(double timeStep, PhysicsPipeline pipeline,
		ServerSubLevelContainer container, ServerSubLevel subLevel, SableTrain train, SableTrain.Car car,
		CallbackInfo ci) {
		if (car != null && car.subLevelId() != null && SableTurntableRide.isHeld(car.subLevelId()))
			ci.cancel();
	}

}
