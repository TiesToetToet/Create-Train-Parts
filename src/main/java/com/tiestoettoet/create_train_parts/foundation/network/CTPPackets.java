package com.tiestoettoet.create_train_parts.foundation.network;

import com.tiestoettoet.create_train_parts.CreateTrainParts;
import com.tiestoettoet.create_train_parts.content.decoration.slidingDoor.BothHalvesPacket;
import com.tiestoettoet.create_train_parts.content.trains.accumulator.TrainBatteryPacket;
import com.tiestoettoet.create_train_parts.content.trains.catenary.AssembleElectricTrainPacket;

import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** The mod's own packets. */
@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.MOD)
public class CTPPackets {

	private static final String VERSION = "1";
	public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
		CreateTrainParts.asResource("main"), () -> VERSION, VERSION::equals, VERSION::equals);

	@SubscribeEvent
	public static void register(FMLCommonSetupEvent event) {
		int id = 0;
		CHANNEL.messageBuilder(AssembleElectricTrainPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
			.encoder(AssembleElectricTrainPacket::encode)
			.decoder(AssembleElectricTrainPacket::decode)
			.consumerNetworkThread(AssembleElectricTrainPacket::handle)
			.add();
		CHANNEL.messageBuilder(TrainBatteryPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
			.encoder(TrainBatteryPacket::encode)
			.decoder(TrainBatteryPacket::decode)
			.consumerMainThread(TrainBatteryPacket::handle)
			.add();
		CHANNEL.messageBuilder(BothHalvesPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
			.encoder(BothHalvesPacket::encode)
			.decoder(BothHalvesPacket::decode)
			.consumerMainThread(BothHalvesPacket::handle)
			.add();
	}

}
