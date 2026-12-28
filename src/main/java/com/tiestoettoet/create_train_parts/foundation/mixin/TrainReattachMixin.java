package com.tiestoettoet.create_train_parts.foundation.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.simibubi.create.content.trains.entity.Train;
import com.tiestoettoet.create_train_parts.content.trains.turntable.TurntableHolds;

import java.util.UUID;

import net.minecraft.world.level.Level;

/**
 * A train on a turning track turntable stays off the tracks, rather than
 * finding none, being marked derailed and telling its passengers so. The
 * turntable puts it back once its track is laid again.
 */
@Mixin(value = Train.class, remap = false)
public class TrainReattachMixin {

	@Shadow
	public UUID id;

	@Inject(method = "reattachToTracks", at = @At("HEAD"), cancellable = true)
	private void createTrainParts$waitForTurntable(Level level, CallbackInfo ci) {
		if (TurntableHolds.isHeld(level.isClientSide(), id))
			ci.cancel();
	}

}
