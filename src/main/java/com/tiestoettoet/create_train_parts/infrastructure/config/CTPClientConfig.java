package com.tiestoettoet.create_train_parts.infrastructure.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client settings for Create Train Parts: each player's own choices. */
public class CTPClientConfig {

	public static final ModConfigSpec SPEC;
	public static final ModConfigSpec.BooleanValue SHOW_SPEEDOMETER;

	static {
		ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
		SHOW_SPEEDOMETER = builder
			.comment("Show the round speedometer beside the hotbar while driving a train with goggles on.")
			.define("showSpeedometer", true);
		SPEC = builder.build();
	}

}
