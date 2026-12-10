package com.tiestoettoet.create_train_parts.foundation.mixin;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.graph.DimensionPalette;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.tiestoettoet.create_train_parts.content.trains.catenary.ElectricTrain;
import com.tiestoettoet.create_train_parts.infrastructure.config.CTPServerConfig;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A train whose pantograph touches a live wire runs faster, like a train with
 * fuel in it does. Electricity takes over from coal: none is burnt and the
 * electric speeds apply, not the coal ones. Out of loaded chunks no pantograph
 * can check the wire, so the train stays as it was until it comes back.
 */
@Mixin(value = Train.class, remap = false)
public abstract class ElectricTrainMixin implements ElectricTrain {

	/** Ticks after the last touch that the train still counts as touching, to bridge gaps at masts. */
	@Unique
	private static final int createTrainParts$GRACE = 10;

	@Shadow
	public List<Carriage> carriages;

	@Unique
	private long createTrainParts$lastTouch = Long.MIN_VALUE / 2;
	@Unique
	private boolean createTrainParts$electric;

	@Override
	public void createTrainParts$touchWire(long gameTime) {
		createTrainParts$lastTouch = gameTime;
	}

	@Override
	public boolean createTrainParts$isElectric() {
		return createTrainParts$electric;
	}

	@Override
	public boolean createTrainParts$touchingWire(long gameTime) {
		return gameTime - createTrainParts$lastTouch <= createTrainParts$GRACE;
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void createTrainParts$checkWire(Level level, CallbackInfo ci) {
		if (level.isClientSide)
			return;
		for (Carriage carriage : carriages) {
			if (carriage.anyAvailableEntity() != null) {
				createTrainParts$electric = createTrainParts$touchingWire(level.getGameTime());
				return;
			}
		}
	}

	/** On a live wire no coal is burnt: it stays in the tank for later. */
	@Inject(method = "burnFuel", at = @At("HEAD"), cancellable = true)
	private void createTrainParts$saveFuel(CallbackInfo ci) {
		if (createTrainParts$electric)
			ci.cancel();
	}

	/** Electric speeds replace the coal ones rather than adding to them. */
	@ModifyReturnValue(method = "maxSpeed", at = @At("RETURN"))
	private float createTrainParts$electricTopSpeed(float original) {
		if (!createTrainParts$electric)
			return original;
		return CTPServerConfig.ELECTRIC_TRAIN_TOP_SPEED.get().floatValue() / 20;
	}

	@ModifyReturnValue(method = "maxTurnSpeed", at = @At("RETURN"))
	private float createTrainParts$electricTurnSpeed(float original) {
		if (!createTrainParts$electric)
			return original;
		return CTPServerConfig.ELECTRIC_TRAIN_TURNING_TOP_SPEED.get().floatValue() / 20;
	}

	@ModifyReturnValue(method = "acceleration", at = @At("RETURN"))
	private float createTrainParts$electricAcceleration(float original) {
		if (!createTrainParts$electric)
			return original;
		return CTPServerConfig.ELECTRIC_TRAIN_ACCELERATION.get().floatValue() / 400;
	}

	@ModifyReturnValue(method = "write", at = @At("RETURN"))
	private CompoundTag createTrainParts$writeElectric(CompoundTag tag) {
		tag.putBoolean("CreateTrainPartsElectric", createTrainParts$electric);
		return tag;
	}

	@Inject(method = "read", at = @At("RETURN"))
	private static void createTrainParts$readElectric(CompoundTag tag, HolderLookup.Provider registries,
		Map<UUID, TrackGraph> trackNetworks, DimensionPalette dimensions, CallbackInfoReturnable<Train> cir) {
		((ElectricTrainMixin) (Object) cir.getReturnValue()).createTrainParts$electric =
			tag.getBoolean("CreateTrainPartsElectric");
	}

}
