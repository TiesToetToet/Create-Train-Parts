package com.tiestoettoet.create_train_parts.foundation.network;

import com.tiestoettoet.create_train_parts.content.decoration.slidingDoor.BothHalvesPacket;

import com.tiestoettoet.create_train_parts.content.trains.accumulator.TrainBatteryPacket;
import com.tiestoettoet.create_train_parts.content.trains.catenary.AssembleElectricTrainPacket;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** The mod's own packets. */
@EventBusSubscriber(bus = EventBusSubscriber.Bus.MOD)
public class CTPPackets {

	@SubscribeEvent
	public static void register(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar registrar = event.registrar("1");
		registrar.playToServer(AssembleElectricTrainPacket.TYPE, AssembleElectricTrainPacket.STREAM_CODEC,
			AssembleElectricTrainPacket::handle);
		registrar.playToServer(BothHalvesPacket.TYPE, BothHalvesPacket.STREAM_CODEC, BothHalvesPacket::handle);
		registrar.playToClient(TrainBatteryPacket.TYPE, TrainBatteryPacket.STREAM_CODEC, TrainBatteryPacket::handle);
	}

}
