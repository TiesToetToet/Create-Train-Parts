package com.tiestoettoet.create_train_parts.foundation.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.simibubi.create.content.trains.entity.TrainMigration;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;

import net.createmod.catnip.data.Couple;
import net.minecraft.world.phys.Vec3;

/** A detached train point's old track and position, moved along when a track turntable turns it. */
@Mixin(value = TrainMigration.class, remap = false)
public interface TrainMigrationAccessor {

	@Accessor("locations")
	Couple<TrackNodeLocation> createTrainParts$getLocations();

	@Accessor("locations")
	void createTrainParts$setLocations(Couple<TrackNodeLocation> locations);

	@Accessor("fallback")
	Vec3 createTrainParts$getFallback();

	@Accessor("fallback")
	void createTrainParts$setFallback(Vec3 fallback);

}
