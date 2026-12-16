package com.tiestoettoet.create_train_parts.foundation.mixin;

import com.simibubi.create.content.trains.station.StationBlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = StationBlockEntity.class, remap = false)
public interface StationBlockEntityAccessor {

	@Accessor("assemblyLength")
	int createTrainParts$getAssemblyLength();

	@Accessor("bogeyCount")
	int createTrainParts$getBogeyCount();

}
