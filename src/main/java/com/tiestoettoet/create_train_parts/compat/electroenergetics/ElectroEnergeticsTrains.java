package com.tiestoettoet.create_train_parts.compat.electroenergetics;

import com.george_vi.electroenergetics.config.CEEConfigs;
import com.george_vi.electroenergetics.content.railway_electrification.ElectricTrainData;
import com.george_vi.electroenergetics.mixin_interfaces.ICEETrainExtension;
import com.george_vi.electroenergetics.mixin_interfaces.IPantographList;
import com.simibubi.create.content.trains.entity.CarriageContraption;
import com.simibubi.create.content.trains.entity.Train;

import net.neoforged.fml.ModList;

/**
 * Runs our electric trains under the wires of Create: Electro Energetics,
 * with its pantographs. That mod only simulates trains that carry one of its
 * electric motors, so our electric carriages with its pantographs count as
 * having one. It then connects them to its wires as its own trains, with
 * their load on its network, and works out the voltage they get, which is
 * what powers them, see {@link #poweredByTheirWire}.
 */
public final class ElectroEnergeticsTrains {

	public static final String MOD_ID = "electroenergetics";

	private static Boolean loaded;

	private ElectroEnergeticsTrains() {}

	public static boolean isLoaded() {
		if (loaded == null)
			loaded = ModList.get() != null && ModList.get().isLoaded(MOD_ID);
		return loaded;
	}

	/** Called for each carriage of an electric train being assembled. */
	public static void assembleElectric(CarriageContraption contraption) {
		if (isLoaded())
			Impl.assembleElectric(contraption);
	}

	/**
	 * Whether that mod's simulation gives the train enough voltage to run on,
	 * as it would need for its own trains.
	 */
	public static boolean poweredByTheirWire(Train train) {
		return isLoaded() && Impl.poweredByTheirWire(train);
	}

	/** Only loaded with the mod installed. */
	private static final class Impl {

		static void assembleElectric(CarriageContraption contraption) {
			IPantographList extension = (IPantographList) contraption;
			if (!extension.electroEnergetics$getPantographList().isEmpty())
				extension.electroEnergetics$setElectricMotor(true);
		}

		static boolean poweredByTheirWire(Train train) {
			ElectricTrainData data = ((ICEETrainExtension) train).getElectricTrainData();
			return data != null && data.lastVoltage > CEEConfigs.server().voltageValues.trainMinVoltage.get();
		}
	}

}
