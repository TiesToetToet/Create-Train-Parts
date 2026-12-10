package com.tiestoettoet.create_train_parts.foundation.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.simibubi.create.content.trains.entity.CarriageContraption;
import com.tiestoettoet.create_train_parts.content.trains.catenary.ElectricContraption;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Saves and syncs whether the carriage belongs to an electric train. */
@Mixin(value = CarriageContraption.class, remap = false)
public abstract class CarriageContraptionMixin implements ElectricContraption {

	@Unique
	private boolean createTrainParts$electricOnly;

	@Override
	public void createTrainParts$setElectricOnly(boolean electricOnly) {
		createTrainParts$electricOnly = electricOnly;
	}

	@Override
	public boolean createTrainParts$isElectricOnly() {
		return createTrainParts$electricOnly;
	}

	@ModifyReturnValue(method = "writeNBT", at = @At("RETURN"))
	private CompoundTag createTrainParts$writeElectric(CompoundTag tag, HolderLookup.Provider registries, boolean spawnPacket) {
		if (createTrainParts$electricOnly)
			tag.putBoolean("CreateTrainPartsElectricOnly", true);
		return tag;
	}

	@Inject(method = "readNBT", at = @At("RETURN"))
	private void createTrainParts$readElectric(Level world, CompoundTag nbt, boolean spawnData, CallbackInfo ci) {
		createTrainParts$electricOnly = nbt.getBoolean("CreateTrainPartsElectricOnly");
	}

}
