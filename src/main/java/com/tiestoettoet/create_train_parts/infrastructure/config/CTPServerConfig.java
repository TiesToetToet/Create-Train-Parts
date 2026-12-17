package com.tiestoettoet.create_train_parts.infrastructure.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server settings for Create Train Parts. Speeds in blocks per second, like Create's own train settings. */
public class CTPServerConfig {

	public static final ModConfigSpec SPEC;
	public static final ModConfigSpec.DoubleValue ELECTRIC_TRAIN_TOP_SPEED;
	public static final ModConfigSpec.DoubleValue ELECTRIC_TRAIN_TURNING_TOP_SPEED;
	public static final ModConfigSpec.DoubleValue ELECTRIC_TRAIN_ACCELERATION;
	public static final ModConfigSpec.DoubleValue ELECTRIC_FULL_VOLTAGE_SPEED;
	public static final ModConfigSpec.DoubleValue ELECTRIC_TRAIN_LOAD_ACCELERATING;
	public static final ModConfigSpec.DoubleValue ELECTRIC_TRAIN_LOAD_CRUISING;
	public static final ModConfigSpec.IntValue CATENARY_ENERGY_CAPACITY;
	public static final ModConfigSpec.IntValue CATENARY_ENERGY_TRANSFER;
	public static final ModConfigSpec.DoubleValue GENERATOR_ENERGY_PER_RPM;
	public static final ModConfigSpec.DoubleValue ENERGY_PER_STRESS_UNIT;
	public static final ModConfigSpec.IntValue PANTOGRAPH_ENERGY_OUTPUT;
	public static final ModConfigSpec.IntValue ACCUMULATOR_CAPACITY;
	public static final ModConfigSpec.IntValue ACCUMULATOR_TRANSFER;
	public static final ModConfigSpec.IntValue ACCUMULATOR_CHARGE_RATE;
	public static final ModConfigSpec.IntValue MAX_ACCUMULATORS_PER_TRAIN;
	public static final ModConfigSpec.DoubleValue BATTERY_TRAIN_TOP_SPEED;
	public static final ModConfigSpec.DoubleValue BATTERY_TRAIN_TURNING_TOP_SPEED;
	public static final ModConfigSpec.DoubleValue BATTERY_TRAIN_ACCELERATION;
	public static final ModConfigSpec.DoubleValue BATTERY_DRAIN_MULTIPLIER;
	public static final ModConfigSpec.DoubleValue REGENERATIVE_BRAKING;

	static {
		ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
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
		ELECTRIC_FULL_VOLTAGE_SPEED = builder
			.comment("How fast, in RPM, a catenary generator turns to give full voltage. Slower ones give less, and electric",
				"trains go slower and accelerate less to match: half the RPM, half the speed.")
			.defineInRange("electricFullVoltageSpeed", 256d, 1, 256);
		ELECTRIC_TRAIN_LOAD_ACCELERATING = builder
			.comment("Stress, in stress units, an electric train puts on the generators feeding its wire while it accelerates.",
				"The generators of one stretch of wire share it.")
			.defineInRange("electricTrainLoadAccelerating", 1024d, 0, 1000000);
		ELECTRIC_TRAIN_LOAD_CRUISING = builder
			.comment("Stress, in stress units, an electric train puts on the generators feeding its wire while it keeps its speed.")
			.defineInRange("electricTrainLoadCruising", 256d, 0, 1000000);
		builder.pop();

		builder.comment("Energy (FE), as used by mods like Create Crafts & Additions").push("energy");
		CATENARY_ENERGY_CAPACITY = builder
			.comment("Energy a catenary generator or connector can store.")
			.defineInRange("catenaryEnergyCapacity", 100000, 1, Integer.MAX_VALUE);
		CATENARY_ENERGY_TRANSFER = builder
			.comment("Most energy per tick a catenary generator or connector takes in or gives out.")
			.defineInRange("catenaryEnergyTransfer", 8192, 1, Integer.MAX_VALUE);
		GENERATOR_ENERGY_PER_RPM = builder
			.comment("Energy per tick a turning catenary generator makes for each RPM, for other mods to take out.",
				"At 256 RPM the default makes 1024 per tick.")
			.defineInRange("generatorEnergyPerRpm", 4d, 0, 1000);
		ENERGY_PER_STRESS_UNIT = builder
			.comment("When the wire runs on energy instead of rotation, the energy per tick trains use for each stress unit",
				"of load they would put on a generator. Energy gives full voltage while it lasts.")
			.defineInRange("energyPerStressUnit", 1d, 0, 1000);
		PANTOGRAPH_ENERGY_OUTPUT = builder
			.comment("Most energy per tick a pantograph on a Sable train, like one of Loconautics, takes from a live wire",
				"and gives to the blocks next to it, such as an electric motor. It puts a load on the wire's generators",
				"of this much divided by 'energyPerStressUnit'.")
			.defineInRange("pantographEnergyOutput", 2048, 0, Integer.MAX_VALUE);
		builder.pop();

		builder.comment("Train accumulators: batteries a train carries, to drive where there is no wire").push("accumulator");
		ACCUMULATOR_CAPACITY = builder
			.comment("Energy (FE) one train accumulator stores.")
			.defineInRange("accumulatorCapacity", 250000, 1, Integer.MAX_VALUE);
		ACCUMULATOR_TRANSFER = builder
			.comment("Most energy per tick a placed accumulator takes in or gives out through its sides.")
			.defineInRange("accumulatorTransfer", 4096, 1, Integer.MAX_VALUE);
		ACCUMULATOR_CHARGE_RATE = builder
			.comment("Energy per tick each accumulator on a train charges with under a live wire. Charging loads the wire",
				"like a train does, by 'energyPerStressUnit'.")
			.defineInRange("accumulatorChargeRate", 256, 0, Integer.MAX_VALUE);
		MAX_ACCUMULATORS_PER_TRAIN = builder
			.comment("Most accumulator stacks that count on one train; more add nothing. A stack counts whole, however tall.")
			.defineInRange("maxAccumulatorsPerTrain", 8, 1, 1024);
		BATTERY_TRAIN_TOP_SPEED = builder
			.comment("Top speed, in blocks per second, of a train running on its accumulators.")
			.defineInRange("batteryTrainTopSpeed", 30d, 0, 1000);
		BATTERY_TRAIN_TURNING_TOP_SPEED = builder
			.comment("Top speed in turns, in blocks per second, of a train running on its accumulators.")
			.defineInRange("batteryTrainTurningTopSpeed", 15d, 0, 1000);
		BATTERY_TRAIN_ACCELERATION = builder
			.comment("Acceleration, in blocks per second per second, of a train running on its accumulators.")
			.defineInRange("batteryTrainAcceleration", 2.5d, 0, 1000);
		BATTERY_DRAIN_MULTIPLIER = builder
			.comment("How much harder driving is on accumulators than on the wire: a train on its accumulators uses this",
				"many times the energy its load would take from an energy-fed wire.")
			.defineInRange("batteryDrainMultiplier", 4d, 0, 1000);
		REGENERATIVE_BRAKING = builder
			.comment("Share of the energy it took to reach a speed that coasting down from it puts back in the accumulators.",
				"Only rolling out counts: holding the brake (driving against the direction of travel) uses friction brakes",
				"and gives nothing back.")
			.defineInRange("regenerativeBraking", .4d, 0, 1);
		builder.pop();

		SPEC = builder.build();
	}

	/**
	 * A value that also works before the server config is loaded, like in a
	 * ponder opened from the title screen: the default then.
	 */
	public static int orDefault(ModConfigSpec.IntValue value) {
		return SPEC.isLoaded() ? value.get() : value.getDefault();
	}

}
