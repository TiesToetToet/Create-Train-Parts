package com.tiestoettoet.create_train_parts.compat.createaddition;

import com.tiestoettoet.create_train_parts.CreateTrainParts;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryNetwork;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Ticks the overhead wire's Crafts & Additions feeders, when that mod is there. */
@EventBusSubscriber(modid = CreateTrainParts.MOD_ID)
public final class CreateAdditionEvents {

	private CreateAdditionEvents() {}

	@SubscribeEvent
	public static void onLevelTick(LevelTickEvent.Post event) {
		if (event.getLevel() instanceof ServerLevel level && CreateAdditionCompat.isLoaded())
			CatenaryNetwork.get(level).tickForeign();
	}

}
