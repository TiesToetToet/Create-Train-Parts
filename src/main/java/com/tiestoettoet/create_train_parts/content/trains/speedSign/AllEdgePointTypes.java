package com.tiestoettoet.create_train_parts.content.trains.speedSign;

import com.simibubi.create.content.trains.graph.EdgePointType;
import com.tiestoettoet.create_train_parts.CreateTrainParts;

public class AllEdgePointTypes {

	public static final EdgePointType<SpeedSignPoint> SPEED_SIGN =
		EdgePointType.register(CreateTrainParts.asResource("speed_sign"), SpeedSignPoint::new);

	/** Loads the class, so the types exist before any track graph is read. */
	public static void register() {}

}
