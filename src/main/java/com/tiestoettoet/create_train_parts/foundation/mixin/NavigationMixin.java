package com.tiestoettoet.create_train_parts.foundation.mixin;

import com.simibubi.create.content.trains.entity.Navigation;
import com.tiestoettoet.create_train_parts.content.trains.speedSign.SpeedSigns;

import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Scheduled trains brake ahead of speed signs on their route. */
@Mixin(value = Navigation.class, remap = false)
public abstract class NavigationMixin {

	@Inject(method = "tick", at = @At(value = "INVOKE",
		target = "Lcom/simibubi/create/content/trains/entity/Train;approachTargetSpeed(F)V"))
	private void createTrainParts$brakeForSpeedSigns(Level level, CallbackInfo ci) {
		SpeedSigns.brakeForSignsAhead((Navigation) (Object) this);
	}

}
