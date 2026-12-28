package com.tiestoettoet.create_train_parts.compat.loconautics;

import java.util.UUID;

import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.spawn.SableTrainSpawner;
import com.lycoris.loconautics.trainphysics.state.SableTrainRegistry;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;

/**
 * A Loconautics physics train a track turntable has turned, put on the track
 * laid down beneath it. Only loaded with Loconautics.
 */
public final class LoconauticsTurntable {

	private LoconauticsTurntable() {}

	public static void putOnTrack(UUID id, ServerSubLevel subLevel) {
		SableTrain train = SableTrainRegistry.bySubLevel(id);
		if (train != null)
			SableTrainSpawner.reseatOnRail(train, subLevel);
	}

}
