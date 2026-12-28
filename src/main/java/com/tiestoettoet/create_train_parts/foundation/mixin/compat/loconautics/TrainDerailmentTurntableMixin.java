package com.tiestoettoet.create_train_parts.foundation.mixin.compat.loconautics;

import java.util.UUID;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;

import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.drive.TrainDerailment;
import com.tiestoettoet.create_train_parts.compat.sable.SableTurntableRide;

/**
 * Loconautics looks after a physics train's track every tick: derails it,
 * or puts it back on. A track turntable holds the train itself while it
 * turns it, the track lifted: none of that meanwhile. Once it lets go,
 * Loconautics puts the train on the turned track.
 */
@Mixin(value = TrainDerailment.class, remap = false)
public abstract class TrainDerailmentTurntableMixin {

	@Inject(method = "check", at = @At("HEAD"), cancellable = true)
	private static void createTrainParts$heldByTurntable(SableTrain train, CallbackInfo ci) {
		SableTrain.Car car = train.car();
		UUID subLevel = car == null ? null : car.subLevelId();
		if (subLevel != null && train.level() != null
			&& SableTurntableRide.isSettling(subLevel, train.level().getGameTime()))
			ci.cancel();
	}

	/** Swapping its track beneath it, between the world and a plate, jolts a train: no derailing for the stress on its couplings meanwhile. */
	@Inject(method = "checkCouplingStress", at = @At("HEAD"), cancellable = true)
	private static void createTrainParts$noStressOnTurntable(SableTrain train, ServerSubLevel subLevel,
		CallbackInfoReturnable<Boolean> cir) {
		SableTrain.Car car = train.car();
		UUID id = car == null ? null : car.subLevelId();
		if (id != null && train.level() != null && SableTurntableRide.isRiding(id, train.level().getGameTime()))
			cir.setReturnValue(false);
	}

}
