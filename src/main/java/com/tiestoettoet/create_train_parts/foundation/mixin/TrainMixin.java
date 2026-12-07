package com.tiestoettoet.create_train_parts.foundation.mixin;

import java.util.Map;
import java.util.UUID;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.entity.TravellingPoint.IEdgePointListener;
import com.simibubi.create.content.trains.graph.DimensionPalette;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.tiestoettoet.create_train_parts.content.trains.speedSign.SpeedLimitedTrain;
import com.tiestoettoet.create_train_parts.content.trains.speedSign.SpeedSigns;
import com.tiestoettoet.create_train_parts.content.trains.speedSign.TrainSpeedLimit;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets trains pick up speed signs as they pass them, keeps them to the limit
 * and saves the limit with the train.
 */
@Mixin(value = Train.class, remap = false)
public abstract class TrainMixin implements SpeedLimitedTrain {

	@Unique
	private final TrainSpeedLimit createTrainParts$speedLimit = new TrainSpeedLimit();

	@Override
	public TrainSpeedLimit createTrainParts$getSpeedLimit() {
		return createTrainParts$speedLimit;
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void createTrainParts$trackDirection(Level level, CallbackInfo ci) {
		createTrainParts$speedLimit.moving(((Train) (Object) this).speed);
	}

	@ModifyReturnValue(method = "frontSignalListener", at = @At("RETURN"))
	private IEdgePointListener createTrainParts$frontListener(IEdgePointListener original) {
		return SpeedSigns.listen((Train) (Object) this, original, true);
	}

	@ModifyReturnValue(method = "backSignalListener", at = @At("RETURN"))
	private IEdgePointListener createTrainParts$backListener(IEdgePointListener original) {
		return SpeedSigns.listen((Train) (Object) this, original, false);
	}

	@Inject(method = "approachTargetSpeed", at = @At("HEAD"))
	private void createTrainParts$keepToLimit(float accelerationMod, CallbackInfo ci) {
		SpeedSigns.clampTarget((Train) (Object) this);
	}

	@ModifyReturnValue(method = "write", at = @At("RETURN"))
	private CompoundTag createTrainParts$write(CompoundTag tag) {
		tag.put("CreateTrainPartsSpeedLimit", createTrainParts$speedLimit.write());
		return tag;
	}

	@Inject(method = "read", at = @At("RETURN"))
	private static void createTrainParts$read(CompoundTag tag, HolderLookup.Provider registries,
		Map<UUID, TrackGraph> trackNetworks, DimensionPalette dimensions, CallbackInfoReturnable<Train> cir) {
		SpeedSigns.limitOf(cir.getReturnValue()).read(tag.getCompound("CreateTrainPartsSpeedLimit"));
	}

}
