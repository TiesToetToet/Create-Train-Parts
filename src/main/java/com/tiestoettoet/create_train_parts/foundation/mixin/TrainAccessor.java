package com.tiestoettoet.create_train_parts.foundation.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.entity.TrainMigration;

/** Where a detached train will look for its track again, for the track turntable to turn. */
@Mixin(value = Train.class, remap = false)
public interface TrainAccessor {

	@Accessor("migratingPoints")
	List<TrainMigration> createTrainParts$getMigratingPoints();

}
