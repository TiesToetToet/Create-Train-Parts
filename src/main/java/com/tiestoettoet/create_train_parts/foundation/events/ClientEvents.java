package com.tiestoettoet.create_train_parts.foundation.events;

import com.tiestoettoet.create_train_parts.content.trains.catenary.WoodenGirderWrenchBehavior;
import com.tiestoettoet.create_train_parts.content.trains.speedometer.TrainSpeedometer;

import com.tiestoettoet.create_train_parts.content.trains.bogey.JacobsBogeyConnections;
import com.tiestoettoet.create_train_parts.CreateTrainPartsClient;
import com.tiestoettoet.create_train_parts.content.decoration.slidingWindow.SlidingWindowRangeDisplay;
//import com.tiestoettoet.create_train_parts.content.foundation.blockEntity.behaviour.scrollValue.ScrollOptionRenderer;
import com.tiestoettoet.create_train_parts.foundation.sound.SoundScapes;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(Dist.CLIENT)
public class ClientEvents {
	@SubscribeEvent
    public static void onTick(ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            com.tiestoettoet.create_train_parts.content.trains.turntable.TurntableHolds.clientPreTick();
            com.tiestoettoet.create_train_parts.content.trains.turntable.TurntableRangeDisplay.tick();
            return;
        }

        if (!isGameActive())
            return;

//        ScrollOptionRenderer.tick();
        SoundScapes.tick();
        SlidingWindowRangeDisplay.tick();
        com.tiestoettoet.create_train_parts.content.decoration.trainStep.TrainStepRangeDisplay.tick();
        JacobsBogeyConnections.tick();
        WoodenGirderWrenchBehavior.tick();
        TrainSpeedometer.tick();
        com.tiestoettoet.create_train_parts.content.decoration.slidingDoor.CopycatDoorKeys.tick();
        com.tiestoettoet.create_train_parts.content.trains.turntable.TurntableHolds.clientTick();

    }

    protected static boolean isGameActive() {
        return !(Minecraft.getInstance().level == null || Minecraft.getInstance().player == null);
    }

	@EventBusSubscriber(value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
	public static class ModBusEvents {
		@SubscribeEvent
		public static void registerClientReloadListeners(RegisterClientReloadListenersEvent event) {
			event.registerReloadListener(CreateTrainPartsClient.RESOURCE_RELOAD_LISTENER);
		}
	}
}
