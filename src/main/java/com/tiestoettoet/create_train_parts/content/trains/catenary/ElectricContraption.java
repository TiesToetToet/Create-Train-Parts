package com.tiestoettoet.create_train_parts.content.trains.catenary;

/**
 * Added to Create's CarriageContraption by CarriageContraptionMixin. The
 * carriage itself carries the electric train flag, because unlike the train
 * it is sent to every client, which needs it to leave out the steam.
 */
public interface ElectricContraption {

	void createTrainParts$setElectricOnly(boolean electricOnly);

	boolean createTrainParts$isElectricOnly();

	static boolean isElectricOnly(Object contraption) {
		return contraption instanceof ElectricContraption electric && electric.createTrainParts$isElectricOnly();
	}

}
