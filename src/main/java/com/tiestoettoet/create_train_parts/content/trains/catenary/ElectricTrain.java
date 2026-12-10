package com.tiestoettoet.create_train_parts.content.trains.catenary;

/** Added to Create's Train by ElectricTrainMixin. */
public interface ElectricTrain {

	/** A pantograph on the train touched a live wire at this game time. */
	void createTrainParts$touchWire(long gameTime);

	boolean createTrainParts$isElectric();

}
