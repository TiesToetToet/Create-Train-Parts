package com.tiestoettoet.create_train_parts.infrastructure.config;

import com.tiestoettoet.create_train_parts.CreateTrainParts;

import net.createmod.catnip.config.ui.BaseConfigScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;

/**
 * The config button in the mod list. Client only. Forge 1.20.1 has no config
 * screen of its own, so this uses the one Create's settings open in.
 */
public class CTPConfigScreen {

	public static void register(ModLoadingContext context) {
		context.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
			() -> new ConfigScreenHandler.ConfigScreenFactory(
				(mc, previous) -> new BaseConfigScreen(previous, CreateTrainParts.MOD_ID)));
	}

}
