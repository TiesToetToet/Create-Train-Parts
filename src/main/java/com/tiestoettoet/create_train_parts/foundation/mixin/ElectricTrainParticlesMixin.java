package com.tiestoettoet.create_train_parts.foundation.mixin;

import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.CarriageParticles;
import com.simibubi.create.content.trains.entity.Carriage.DimensionalCarriageEntity;
import com.tiestoettoet.create_train_parts.content.trains.catenary.ElectricContraption;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No steam puffs from an electric-only train when it stops. The brake sparks stay. */
@Mixin(value = CarriageParticles.class, remap = false)
public abstract class ElectricTrainParticlesMixin {

	@Shadow
	CarriageContraptionEntity entity;

	@Inject(method = "tick", at = @At("HEAD"))
	private void createTrainParts$noSteam(DimensionalCarriageEntity dce, CallbackInfo ci) {
		if (entity.getCarriage() != null && ElectricContraption.isElectricOnly(entity.getContraption()))
			entity.getCarriage().train.accumulatedSteamRelease = 0;
	}

}
