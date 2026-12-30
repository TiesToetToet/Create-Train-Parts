package com.tiestoettoet.create_train_parts.compat.loconautics;

import com.lycoris.loconautics.content.analogcontroller.AnalogControllerClientHandler;
import com.lycoris.loconautics.trainphysics.state.SableTrainClientRegistry;
import com.lycoris.loconautics.trainphysics.state.SableTrainClientRegistry.TrainMarker;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.core.BlockPos;

/**
 * The Loconautics physics train driven from an Analog Controller, for the
 * speedometer. Client side, and only loaded with Loconautics.
 */
public final class LoconauticsSpeedometer {

	private LoconauticsSpeedometer() {}

	/**
	 * The driven train's speed and top speed, in blocks per tick, or null when no
	 * Analog Controller on a train is being driven.
	 */
	public static double[] driven() {
		if (!AnalogControllerClientHandler.isControlling())
			return null;
		BlockPos pos = AnalogControllerClientHandler.getMountedPos();
		if (pos == null)
			return null;
		ClientSubLevel subLevel = Sable.HELPER.getContainingClient(pos);
		if (subLevel == null)
			return null;
		TrainMarker train = SableTrainClientRegistry.get(subLevel.getUniqueId());
		return train == null ? null : new double[] { train.speed(), train.topSpeed() };
	}

}
