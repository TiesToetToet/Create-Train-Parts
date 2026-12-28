package com.tiestoettoet.create_train_parts.content.trains.turntable;

import javax.annotation.Nullable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * On 1.21.1 a turntable holds Sable physics trains on its track and turns
 * them with it. Sable is not on 1.20.1, so here there is nothing to hold.
 */
final class TurntableSable {

	private TurntableSable() {}

	@Nullable
	static Object ridersIn(ServerLevel level, AABB area) {
		return null;
	}

	@Nullable
	static Object hold(ServerLevel level, Vec3 pivot, Object riders) {
		return null;
	}

	static void turn(@Nullable Object ride, float from, float to) {}

	static void stopAt(@Nullable Object ride, float degrees) {}

	static void release(@Nullable Object ride) {}

}
