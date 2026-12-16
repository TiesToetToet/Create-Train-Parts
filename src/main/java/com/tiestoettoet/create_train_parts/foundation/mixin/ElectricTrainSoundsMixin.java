package com.tiestoettoet.create_train_parts.foundation.mixin;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import com.simibubi.create.AllSoundEvents.SoundEntry;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.CarriageSounds;
import com.simibubi.create.content.trains.entity.Carriage.DimensionalCarriageEntity;
import com.tiestoettoet.create_train_parts.content.trains.catenary.ElectricContraption;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An electric-only train has no steam engine: no chuffing while it runs and no hiss when it stops. */
@Mixin(value = CarriageSounds.class, remap = false)
public abstract class ElectricTrainSoundsMixin {

	@Shadow
	CarriageContraptionEntity entity;

	@Unique
	private boolean createTrainParts$electricOnly() {
		return ElectricContraption.isElectricOnly(entity.getContraption());
	}

	/** Without built-up steam there is nothing to release on stopping. */
	@Inject(method = "tick", at = @At("HEAD"))
	private void createTrainParts$noSteamBuildUp(DimensionalCarriageEntity dce, CallbackInfo ci) {
		if (createTrainParts$electricOnly())
			entity.getCarriage().train.accumulatedSteamRelease = 0;
	}

	@WrapWithCondition(method = "tick", at = @At(value = "INVOKE",
		target = "Lcom/simibubi/create/AllSoundEvents$SoundEntry;playAt(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/Vec3;FFZ)V"))
	private boolean createTrainParts$noChuffing(SoundEntry sound, Level level, Vec3 pos, float volume, float pitch,
		boolean fade) {
		return !createTrainParts$electricOnly();
	}

}
