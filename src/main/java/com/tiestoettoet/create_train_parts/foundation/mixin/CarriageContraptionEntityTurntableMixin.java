package com.tiestoettoet.create_train_parts.foundation.mixin;

import java.util.Optional;
import java.util.UUID;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.tiestoettoet.create_train_parts.content.trains.turntable.TurntableHolds;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Entity;

/**
 * A carriage of a train on a turning track turntable, on the client. Its
 * train has no track while the turntable holds it, which the client would
 * draw as a derailment, with sparks. It stays on its old track instead, and
 * once let go it looks for its new track every tick rather than every ten.
 */
@Mixin(value = CarriageContraptionEntity.class, remap = false)
public class CarriageContraptionEntityTurntableMixin {

	@Shadow
	private Carriage carriage;

	@Shadow
	@Final
	private static EntityDataAccessor<Optional<UUID>> TRACK_GRAPH;

	@Shadow
	private void updateTrackGraph() {
		throw new AssertionError();
	}

	private boolean createTrainParts$heldOnClient() {
		return carriage != null && ((Entity) (Object) this).level().isClientSide()
			&& TurntableHolds.hasHold(true, carriage.train.id);
	}

	@Inject(method = "updateTrackGraph", at = @At("HEAD"), cancellable = true)
	private void createTrainParts$keepTrackWhileTurning(CallbackInfo ci) {
		if (createTrainParts$heldOnClient() && ((Entity) (Object) this).getEntityData().get(TRACK_GRAPH).isEmpty())
			ci.cancel();
	}

	/** It stands still on the turntable, so its wheels do too. */
	@ModifyArg(method = "tickContraption", at = @At(value = "INVOKE",
		target = "Lcom/simibubi/create/content/trains/entity/CarriageBogey;updateAngles(Lcom/simibubi/create/content/trains/entity/CarriageContraptionEntity;D)V"),
		index = 1)
	private double createTrainParts$stillWheelsWhileTurning(double distanceMoved) {
		return createTrainParts$heldOnClient() ? 0 : distanceMoved;
	}

	@Inject(method = "tickContraption", at = @At("HEAD"))
	private void createTrainParts$findTrackAfterTurning(CallbackInfo ci) {
		if (createTrainParts$heldOnClient() && TurntableHolds.isReleasing(carriage.train.id))
			updateTrackGraph();
	}

}
