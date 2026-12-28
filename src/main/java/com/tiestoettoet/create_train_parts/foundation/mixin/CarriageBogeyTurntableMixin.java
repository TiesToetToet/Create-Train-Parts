package com.tiestoettoet.create_train_parts.foundation.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.tiestoettoet.create_train_parts.content.trains.turntable.TurntableHolds;

import net.minecraft.world.entity.Entity;

/**
 * A bogey points along the track under its wheels. On a turning track
 * turntable that track has been lifted and the wheels stay where they were,
 * so the bogey is turned with its carriage, staying on the turning track.
 */
@Mixin(value = CarriageBogey.class, remap = false)
public class CarriageBogeyTurntableMixin {

	@Unique
	private CarriageContraptionEntity createTrainParts$entity;

	@Inject(method = "updateAngles", at = @At("HEAD"))
	private void createTrainParts$rememberEntity(CarriageContraptionEntity entity, double distanceMoved,
		CallbackInfo ci) {
		createTrainParts$entity = entity;
	}

	@ModifyArg(method = "updateAngles", at = @At(value = "INVOKE",
		target = "Lnet/createmod/catnip/animation/LerpedFloat;setValue(D)V", ordinal = 2), index = 0)
	private double createTrainParts$turnWithTurntable(double yaw) {
		CarriageContraptionEntity entity = createTrainParts$entity;
		if (entity == null || !((Entity) entity).level().isClientSide())
			return yaw;
		// yaw is set as minus the track's direction, and the carriage turns clockwise
		return yaw - TurntableHolds.bogeyTurn(entity);
	}

}
