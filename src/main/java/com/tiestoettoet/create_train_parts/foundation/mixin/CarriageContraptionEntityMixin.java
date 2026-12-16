package com.tiestoettoet.create_train_parts.foundation.mixin;

import java.util.Collection;

import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.tiestoettoet.create_train_parts.content.trains.accumulator.TrainBattery;
import com.tiestoettoet.create_train_parts.content.trains.accumulator.TrainBatteryPacket;
import com.tiestoettoet.create_train_parts.content.trains.catenary.ElectricTrain;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import com.tiestoettoet.create_train_parts.foundation.network.CTPPackets;

import net.minecraftforge.network.PacketDistributor;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sends the driver their train's accumulator state every few ticks, like
 * Create's train HUD, and everyone near the train every half second.
 */
@Mixin(value = CarriageContraptionEntity.class, remap = false)
public abstract class CarriageContraptionEntityMixin {

	@Unique
	private int createTrainParts$batteryCooldown;

	/** Everyone near the train sees its charge in the accumulators' bars. */
	@Inject(method = "tickContraption", at = @At("HEAD"))
	private void createTrainParts$broadcastBattery(CallbackInfo ci) {
		CarriageContraptionEntity self = (CarriageContraptionEntity) (Object) this;
		if (self.level().isClientSide || self.level().getGameTime() % 10 != 0)
			return;
		Carriage carriage = self.getCarriage();
		if (carriage == null)
			return;
		TrainBattery battery = ((ElectricTrain) carriage.train).createTrainParts$battery();
		if (battery.accumulators() > 0)
			CTPPackets.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> self),
				TrainBatteryPacket.of(carriage.train.id, battery));
	}

	@Inject(method = "control", at = @At("HEAD"))
	private void createTrainParts$sendBattery(BlockPos controlsLocalPos, Collection<Integer> heldControls, Player player,
		CallbackInfoReturnable<Boolean> cir) {
		if (!(player instanceof ServerPlayer sp) || createTrainParts$batteryCooldown-- > 0)
			return;
		createTrainParts$batteryCooldown = 2;
		Carriage carriage = ((CarriageContraptionEntity) (Object) this).getCarriage();
		if (carriage == null)
			return;
		TrainBattery battery = ((ElectricTrain) carriage.train).createTrainParts$battery();
		if (battery.accumulators() > 0)
			CTPPackets.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), TrainBatteryPacket.of(carriage.train.id, battery));
	}

}
