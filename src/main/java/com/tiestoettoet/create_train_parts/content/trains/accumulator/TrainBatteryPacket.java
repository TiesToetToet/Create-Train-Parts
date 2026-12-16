package com.tiestoettoet.create_train_parts.content.trains.accumulator;

import java.util.UUID;

import com.tiestoettoet.create_train_parts.CreateTrainParts;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Tells a driver how full their train's accumulators are, for the status bar. */
public record TrainBatteryPacket(UUID train, long energy, long capacity, int mode, boolean powering)
	implements CustomPacketPayload {

	public static final Type<TrainBatteryPacket> TYPE = new Type<>(CreateTrainParts.asResource("train_battery"));
	public static final StreamCodec<ByteBuf, TrainBatteryPacket> STREAM_CODEC = StreamCodec.composite(
		UUIDUtil.STREAM_CODEC, TrainBatteryPacket::train,
		ByteBufCodecs.VAR_LONG, TrainBatteryPacket::energy,
		ByteBufCodecs.VAR_LONG, TrainBatteryPacket::capacity,
		ByteBufCodecs.VAR_INT, TrainBatteryPacket::mode,
		ByteBufCodecs.BOOL, TrainBatteryPacket::powering,
		TrainBatteryPacket::new);

	public static TrainBatteryPacket of(UUID train, TrainBattery battery) {
		return new TrainBatteryPacket(train, battery.energy(), battery.capacity(), battery.mode().ordinal(),
			battery.powering());
	}

	@Override
	public Type<TrainBatteryPacket> type() {
		return TYPE;
	}

	public static void handle(TrainBatteryPacket packet, IPayloadContext context) {
		TrainBatteryClient.update(packet);
	}

}
