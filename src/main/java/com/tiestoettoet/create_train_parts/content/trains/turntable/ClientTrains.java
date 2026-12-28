package com.tiestoettoet.create_train_parts.content.trains.turntable;

import java.util.UUID;

import com.simibubi.create.CreateClient;
import com.simibubi.create.content.trains.entity.Train;

/** Client side handling of the trains a turntable holds. */
final class ClientTrains {

	private ClientTrains() {}

	/**
	 * A train lifted with its track is told it has none, and the client would
	 * draw it derailed, with sparks, and stop lining its carriages up with
	 * their bogeys. It is held on its old track instead, see
	 * CarriageContraptionEntityTurntableMixin.
	 */
	static void keepOnTrack(UUID id) {
		Train train = CreateClient.RAILWAYS.trains.get(id);
		if (train != null)
			train.derailed = false;
	}

}
