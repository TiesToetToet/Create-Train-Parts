package com.tiestoettoet.create_train_parts.compat.createaddition;

import com.tiestoettoet.create_train_parts.CreateTrainParts;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryNetwork;

import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.TickEvent;

/** Ticks the overhead wire's Crafts & Additions feeders, when that mod is there. */
@Mod.EventBusSubscriber(modid = CreateTrainParts.MOD_ID)
public final class CreateAdditionEvents {

	private CreateAdditionEvents() {}

	@SubscribeEvent
	public static void onLevelTick(TickEvent.LevelTickEvent event) {
		if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level && CreateAdditionCompat.isLoaded())
			CatenaryNetwork.get(level).tickForeign();
	}

}
