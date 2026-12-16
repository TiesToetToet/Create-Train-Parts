package com.tiestoettoet.create_train_parts.infrastructure.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Client settings for Create Train Parts: each player's own choices. */
public class CTPClientConfig {

	public static final ForgeConfigSpec SPEC;
	public static final ForgeConfigSpec.BooleanValue SHOW_SPEEDOMETER;

	static {
		ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
		SHOW_SPEEDOMETER = builder
			.comment("Show the round speedometer beside the hotbar while driving a train with goggles on.")
			.define("showSpeedometer", true);
		SPEC = builder.build();
	}

}
