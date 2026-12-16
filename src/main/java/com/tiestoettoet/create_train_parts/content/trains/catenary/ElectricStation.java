package com.tiestoettoet.create_train_parts.content.trains.catenary;

/** Added to Create's StationBlockEntity by StationBlockEntityMixin. */
public interface ElectricStation {

	/** Makes the next assembly at this station build an electric train. */
	void createTrainParts$requestElectric();

}
