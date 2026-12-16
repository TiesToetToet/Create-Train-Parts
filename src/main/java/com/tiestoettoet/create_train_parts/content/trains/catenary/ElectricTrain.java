package com.tiestoettoet.create_train_parts.content.trains.catenary;

/** Added to Create's Train by ElectricTrainMixin. */
public interface ElectricTrain {

	/** A pantograph on the train touched a live wire at this game time. */
	void createTrainParts$touchWire(long gameTime);

	boolean createTrainParts$isElectric();

	/** Whether a pantograph touched a live wire lately. Works on the client too, where it is told by the pantograph's own check. */
	boolean createTrainParts$touchingWire(long gameTime);

	/** Assembled as an electric train at a station: no wire, no driving, and never any coal or steam. */
	void createTrainParts$setElectricOnly(boolean electricOnly);

	boolean createTrainParts$isElectricOnly();

}
