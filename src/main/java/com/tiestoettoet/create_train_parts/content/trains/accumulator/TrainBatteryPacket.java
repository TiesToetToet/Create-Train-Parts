package com.tiestoettoet.create_train_parts.content.trains.accumulator;

import java.util.UUID;
import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/** Tells a driver how full their train's accumulators are, for the status bar. */
public record TrainBatteryPacket(UUID train, long energy, long capacity, int mode, boolean powering) {

	public static TrainBatteryPacket of(UUID train, TrainBattery battery) {
		return new TrainBatteryPacket(train, battery.energy(), battery.capacity(), battery.mode().ordinal(),
			battery.powering());
	}

	public void encode(FriendlyByteBuf buffer) {
		buffer.writeUUID(train);
		buffer.writeVarLong(energy);
		buffer.writeVarLong(capacity);
		buffer.writeVarInt(mode);
		buffer.writeBoolean(powering);
	}

	public static TrainBatteryPacket decode(FriendlyByteBuf buffer) {
		return new TrainBatteryPacket(buffer.readUUID(), buffer.readVarLong(), buffer.readVarLong(),
			buffer.readVarInt(), buffer.readBoolean());
	}

	/** Runs on the client's main thread. */
	public static void handle(TrainBatteryPacket packet, Supplier<NetworkEvent.Context> context) {
		TrainBatteryClient.update(packet);
	}

}
