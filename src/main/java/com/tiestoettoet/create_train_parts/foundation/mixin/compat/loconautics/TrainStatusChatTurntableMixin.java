package com.tiestoettoet.create_train_parts.foundation.mixin.compat.loconautics;

import java.util.UUID;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.lycoris.loconautics.common.train.TrainStatusChat;
import com.lycoris.loconautics.trainphysics.SableTrain;
import com.tiestoettoet.create_train_parts.compat.sable.SableTurntableRide;

/**
 * No word of a physics train coming off or back on its track while a track
 * turntable turns it, or just after, as it is put on the turned track.
 */
@Mixin(value = TrainStatusChat.class, remap = false)
public abstract class TrainStatusChatTurntableMixin {

	@Inject(method = "derailed", at = @At("HEAD"), cancellable = true)
	private static void createTrainParts$quietDerail(SableTrain train, String status, CallbackInfo ci) {
		if (createTrainParts$heldByTurntable(train))
			ci.cancel();
	}

	@Inject(method = "backOnTrack", at = @At("HEAD"), cancellable = true)
	private static void createTrainParts$quietBackOnTrack(SableTrain train, CallbackInfo ci) {
		if (createTrainParts$heldByTurntable(train))
			ci.cancel();
	}

	@Unique
	private static boolean createTrainParts$heldByTurntable(SableTrain train) {
		SableTrain.Car car = train.car();
		UUID subLevel = car == null ? null : car.subLevelId();
		return subLevel != null && train.level() != null
			&& SableTurntableRide.isRiding(subLevel, train.level().getGameTime());
	}

}
