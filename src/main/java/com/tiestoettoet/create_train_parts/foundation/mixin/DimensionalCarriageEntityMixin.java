package com.tiestoettoet.create_train_parts.foundation.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.simibubi.create.content.trains.entity.Carriage.DimensionalCarriageEntity;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.tiestoettoet.create_train_parts.content.trains.turntable.TurntableHolds;

/** Turns the carriages of a train on a turning track turntable along with it. */
@Mixin(value = DimensionalCarriageEntity.class, remap = false)
public class DimensionalCarriageEntityMixin {

	@Inject(method = "alignEntity", at = @At("RETURN"))
	private void createTrainParts$turnWithTurntable(CarriageContraptionEntity entity, CallbackInfo ci) {
		TurntableHolds.turn((DimensionalCarriageEntity) (Object) this, entity);
	}

}
