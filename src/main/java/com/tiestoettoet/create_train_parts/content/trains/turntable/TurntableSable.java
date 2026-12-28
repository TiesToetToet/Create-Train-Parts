package com.tiestoettoet.create_train_parts.content.trains.turntable;

import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import com.tiestoettoet.create_train_parts.compat.sable.SableCompat;
import com.tiestoettoet.create_train_parts.compat.sable.SableTurntableRide;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/**
 * A turntable's hold on Sable sub-levels on its track, held out of physics
 * and turned with it, as objects it need not know the class of:
 * {@link SableTurntableRide} is only loaded with Sable.
 */
final class TurntableSable {

	private static final boolean LOADED = ModList.get().isLoaded(SableCompat.SABLE);

	private TurntableSable() {}

	/** The Sable sub-levels in the box, or null for none. */
	@Nullable
	static Object ridersIn(ServerLevel level, AABB area) {
		return LOADED ? SableTurntableRide.ridersIn(level, area) : null;
	}

	@Nullable
	@SuppressWarnings("unchecked")
	static Object hold(ServerLevel level, Vec3 pivot, Object riders) {
		return LOADED && riders instanceof List<?> list ? SableTurntableRide.hold(level, pivot, (List<UUID>) list) : null;
	}

	static void turn(@Nullable Object ride, float from, float to) {
		if (LOADED && ride instanceof SableTurntableRide held)
			held.turn(from, to);
	}

	static void stopAt(@Nullable Object ride, float degrees) {
		if (LOADED && ride instanceof SableTurntableRide held)
			held.stopAt(degrees);
	}

	static void release(@Nullable Object ride) {
		if (LOADED && ride instanceof SableTurntableRide held)
			held.release();
	}

}
