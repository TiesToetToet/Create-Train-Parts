package com.tiestoettoet.create_train_parts.content.trains.catenary;

import com.tiestoettoet.create_train_parts.content.trains.accumulator.TrainBattery;

/** Added to Create's Train by ElectricTrainMixin. */
public interface ElectricTrain {

	/**
	 * A pantograph on the train touched a live wire at this game time, with
	 * this voltage (a share of full voltage). Returns whether it was the
	 * first touch this tick, so a train with two pantographs draws power once.
	 */
	boolean createTrainParts$touchWire(long gameTime, float voltage);

	boolean createTrainParts$isElectric();

	/** Whether a pantograph touched a live wire lately. Works on the client too, where it is told by the pantograph's own check. */
	boolean createTrainParts$touchingWire(long gameTime);

	/** Assembled as an electric train at a station: no wire, no driving, and never any coal or steam. */
	void createTrainParts$setElectricOnly(boolean electricOnly);

	boolean createTrainParts$isElectricOnly();

	/** The train's accumulators, pooled. */
	TrainBattery createTrainParts$battery();

}
