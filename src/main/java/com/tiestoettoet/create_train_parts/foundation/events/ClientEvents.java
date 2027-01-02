package com.tiestoettoet.create_train_parts.foundation.events;

import com.tiestoettoet.create_train_parts.content.trains.catenary.WoodenGirderWrenchBehavior;
import com.tiestoettoet.create_train_parts.content.trains.speedometer.TrainSpeedometer;

import com.tiestoettoet.create_train_parts.content.trains.bogey.JacobsBogeyConnections;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.contraptions.actors.seat.ContraptionPlayerPassengerRotation;
import com.simibubi.create.content.contraptions.actors.trainControls.ControlsHandler;
import com.simibubi.create.content.kinetics.fan.AirCurrent;
import com.simibubi.create.content.redstone.link.controller.LinkedControllerClientHandler;
import com.tiestoettoet.create_train_parts.compat.sable.SableBellowConnectionsClient;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.DefaultSuperRenderTypeBuffer;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import com.tiestoettoet.create_train_parts.CreateTrainPartsClient;
import com.tiestoettoet.create_train_parts.content.decoration.slidingWindow.SlidingWindowRangeDisplay;
//import com.tiestoettoet.create_train_parts.content.foundation.blockEntity.behaviour.scrollValue.ScrollOptionRenderer;
import com.tiestoettoet.create_train_parts.foundation.sound.SoundScapes;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import com.tiestoettoet.create_train_parts.content.decoration.slidingWindow.SlidingWindowRangeDisplay;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(Dist.CLIENT)
public class ClientEvents {
    @SubscribeEvent
    public static void onTickPre(ClientTickEvent.Pre event) {
        com.tiestoettoet.create_train_parts.content.trains.turntable.TurntableHolds.clientPreTick();
        com.tiestoettoet.create_train_parts.content.trains.turntable.TurntableRangeDisplay.tick();
        onTick(true);
    }

    @SubscribeEvent
    public static void onTickPost(ClientTickEvent.Post event) {
        onTick(false);
    }

    public static void onTick(boolean isPreEvent) {
        if (isPreEvent)
            return;

        if (!isGameActive())
            return;

		SoundScapes.tick();
		SlidingWindowRangeDisplay.tick();
		com.tiestoettoet.create_train_parts.content.decoration.trainStep.TrainStepRangeDisplay.tick();
		JacobsBogeyConnections.tick();
		WoodenGirderWrenchBehavior.tick();
		TrainSpeedometer.tick();
		com.tiestoettoet.create_train_parts.content.decoration.slidingDoor.CopycatDoorKeys.tick();
		com.tiestoettoet.create_train_parts.content.trains.turntable.TurntableHolds.clientTick();
    }

    @SubscribeEvent
    public static void onRenderWorld(RenderLevelStageEvent event) {
//        System.out.println("RenderLevelStageEvent: " + event.getStage());
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES)
            return;

        PoseStack ms = event.getPoseStack();
        ms.pushPose();
        SuperRenderTypeBuffer buffer = DefaultSuperRenderTypeBuffer.getInstance();
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera()
                .getPosition();

        SableBellowConnectionsClient.renderAll(ms, buffer, camera, AnimationTickHolder.getPartialTicks());

        buffer.draw();
        RenderSystem.enableCull();
        ms.popPose();

        ContraptionPlayerPassengerRotation.frame();
//        ScrollOptionRenderer.tick();

    }

    protected static boolean isGameActive() {
        return !(Minecraft.getInstance().level == null || Minecraft.getInstance().player == null);
    }

	@SubscribeEvent
	public static void registerClientReloadListeners(RegisterClientReloadListenersEvent event) {
		event.registerReloadListener(CreateTrainPartsClient.RESOURCE_RELOAD_LISTENER);
	}
}
