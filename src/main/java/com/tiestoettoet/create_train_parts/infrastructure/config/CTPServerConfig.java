package com.tiestoettoet.create_train_parts.infrastructure.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Server settings for Create Train Parts. Speeds in blocks per second, like Create's own train settings. */
public class CTPServerConfig {

	public static final ForgeConfigSpec SPEC;
	public static final ForgeConfigSpec.DoubleValue ELECTRIC_TRAIN_TOP_SPEED;
	public static final ForgeConfigSpec.DoubleValue ELECTRIC_TRAIN_TURNING_TOP_SPEED;
	public static final ForgeConfigSpec.DoubleValue ELECTRIC_TRAIN_ACCELERATION;

	static {
		ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
		builder.comment("Trains whose pantograph touches a live overhead wire").push("electricTrains");
		ELECTRIC_TRAIN_TOP_SPEED = builder
			.comment("Top speed of electric trains, in blocks per second. Coal-powered Create trains do 40.")
			.defineInRange("electricTrainTopSpeed", 50d, 0, 1000);
		ELECTRIC_TRAIN_TURNING_TOP_SPEED = builder
			.comment("Top speed of electric trains in a turn, in blocks per second. Coal-powered Create trains do 20.")
			.defineInRange("electricTrainTurningTopSpeed", 24d, 0, 1000);
		ELECTRIC_TRAIN_ACCELERATION = builder
			.comment("Acceleration of electric trains, in blocks per second squared. Coal-powered Create trains do 3.")
			.defineInRange("electricTrainAcceleration", 4d, 0, 100);
		builder.pop();
		SPEC = builder.build();
	}

}
