package com.tiestoettoet.create_train_parts.foundation.mixin.compat.loconautics;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.spawn.SableTrainSpawner;
import com.tiestoettoet.create_train_parts.compat.sable.SableTurntableRide;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;

/**
 * Loconautics puts a physics train on whatever track is nearest once its own
 * goes. Not while a track turntable holds it, turning its track: it is put
 * on the track again once that is laid down.
 */
@Mixin(value = SableTrainSpawner.class, remap = false)
public abstract class SableTrainSpawnerTurntableMixin {

	@Inject(method = "reseatOnRail", at = @At("HEAD"), cancellable = true)
	private static void createTrainParts$heldByTurntable(SableTrain train, ServerSubLevel subLevel,
		CallbackInfoReturnable<Boolean> cir) {
		SableTrain.Car car = train.car();
		if (car != null && car.subLevelId() != null && SableTurntableRide.isHeld(car.subLevelId()))
			cir.setReturnValue(false);
	}

}
