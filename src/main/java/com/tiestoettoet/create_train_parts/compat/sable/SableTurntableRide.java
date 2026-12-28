package com.tiestoettoet.create_train_parts.compat.sable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import org.joml.Quaterniond;
import org.joml.Vector3d;

import com.tiestoettoet.create_train_parts.CreateTrainParts;
import com.tiestoettoet.create_train_parts.compat.loconautics.LoconauticsTurntable;

import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.platform.SableEventPlatform;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/**
 * Sable sub-levels on a track turntable's track while it turns, a Loconautics
 * physics train say, taken out of physics for the turn: Loconautics does not
 * drive them, and on every physics step they are put where they stood, turned
 * with the track about its middle, at rest. Once the track is laid down
 * turned, they are let go of again, and Loconautics puts the train on the
 * track that is now exactly beneath it. Only loaded with Sable; see
 * {@code TurntableSable}.
 */
public final class SableTurntableRide {

	private record Rider(UUID id, Pose3d start) {}

	/** The rides held now, for each physics step. */
	private static final Set<SableTurntableRide> LIVE = ConcurrentHashMap.newKeySet();
	/**
	 * The sub-levels on turntables, or let go of only just: until when the
	 * track beneath them is being swapped, and until when nothing is said of
	 * them coming off or back on their track. Both are forever while held.
	 */
	private static final Map<UUID, long[]> RIDERS = new ConcurrentHashMap<>();
	/** How long after it lets go Loconautics is left to settle a train on its track before it may derail it, in ticks. */
	private static final long SETTLE = 10;
	/** How long after it lets go nothing is said of a train's track, in ticks. */
	private static final long QUIET_AFTER = 40;
	private static final boolean LOCONAUTICS = ModList.get().isLoaded(SableCompat.LOCONAUTICS);
	private static boolean registered;

	private final ServerLevel level;
	private final Vec3 pivot;
	private final List<Rider> riders = new ArrayList<>();
	/** The angle they go from and to this tick, in degrees clockwise seen from above. */
	private volatile double from, to;

	private SableTurntableRide(ServerLevel level, Vec3 pivot) {
		this.level = level;
		this.pivot = pivot;
	}

	public static void register() {
		if (registered)
			return;
		registered = true;
		SableEventPlatform.INSTANCE.onPhysicsTick(SableTurntableRide::onPhysicsStep);
		SableEventPlatform.INSTANCE.onPostPhysicsTick(SableTurntableRide::onPhysicsStep);
	}

	/** The Sable sub-levels in the box, as ids, or null for none. */
	@Nullable
	public static List<UUID> ridersIn(ServerLevel level, AABB area) {
		if (!(SubLevelContainer.getContainer(level) instanceof ServerSubLevelContainer container))
			return null;
		List<UUID> found = new ArrayList<>();
		for (ServerSubLevel subLevel : container.getAllSubLevels())
			if (!subLevel.isRemoved() && subLevel.boundingBox().intersects(area))
				found.add(subLevel.getUniqueId());
		return found.isEmpty() ? null : found;
	}

	/** Takes them out of physics where they stand, before the track beneath them goes, to be turned about the pivot. */
	@Nullable
	public static SableTurntableRide hold(ServerLevel level, Vec3 pivot, List<UUID> ids) {
		if (!(SubLevelContainer.getContainer(level) instanceof ServerSubLevelContainer container))
			return null;
		SableTurntableRide ride = new SableTurntableRide(level, pivot);
		for (UUID id : ids)
			if (container.getSubLevel(id) instanceof ServerSubLevel subLevel && !subLevel.isRemoved()) {
				ride.riders.add(new Rider(id, new Pose3d(subLevel.logicalPose())));
				RIDERS.put(id, new long[] { Long.MAX_VALUE, Long.MAX_VALUE });
			}
		if (ride.riders.isEmpty())
			return null;
		LIVE.add(ride);
		ride.place(0);
		CreateTrainParts.LOGGER.info("Track turntable holds {} Sable sub-levels out of physics for its turn", ride.riders.size());
		return ride;
	}

	/** Turns them from the one angle to the other over this tick. */
	public void turn(float fromDegrees, float toDegrees) {
		from = fromDegrees;
		to = toDegrees;
		place(toDegrees);
	}

	/** Holds them exactly at this angle. */
	public void stopAt(float degrees) {
		from = to = degrees;
		place(degrees);
	}

	/** Lets go of them, turned as far as they were last, for Loconautics to put on the track laid down beneath them. */
	public void release() {
		LIVE.remove(this);
		place(to);
		long now = level.getGameTime();
		for (Rider rider : riders)
			RIDERS.put(rider.id(), new long[] { now + SETTLE, now + QUIET_AFTER });
		if (!(SubLevelContainer.getContainer(level) instanceof ServerSubLevelContainer container))
			return;
		PhysicsPipeline pipeline = container.physicsSystem().getPipeline();
		for (Rider rider : riders)
			if (container.getSubLevel(rider.id()) instanceof ServerSubLevel subLevel && !subLevel.isRemoved()) {
				pipeline.wakeUp(subLevel);
				if (LOCONAUTICS)
					LoconauticsTurntable.putOnTrack(rider.id(), subLevel);
			}
	}

	/** Whether a turntable holds this sub-level out of physics now. */
	public static boolean isHeld(UUID subLevel) {
		long[] times = RIDERS.get(subLevel);
		return times != null && times[0] == Long.MAX_VALUE;
	}

	/** Whether a turntable holds this sub-level, or let go of it only just, for Loconautics to settle it on its track. */
	public static boolean isSettling(UUID subLevel, long gameTime) {
		long[] times = RIDERS.get(subLevel);
		return times != null && gameTime <= times[0];
	}

	/** Whether a turntable holds this sub-level, or let go of it a little while ago. */
	public static boolean isRiding(UUID subLevel, long gameTime) {
		long[] times = RIDERS.get(subLevel);
		if (times == null)
			return false;
		if (gameTime <= times[1])
			return true;
		RIDERS.remove(subLevel);
		return false;
	}

	private static void onPhysicsStep(SubLevelPhysicsSystem system, double timeStep) {
		if (LIVE.isEmpty())
			return;
		double partial = Math.max(0, Math.min(1, system.getPartialPhysicsTick()));
		for (SableTurntableRide ride : LIVE)
			if (system.getLevel() == ride.level)
				ride.place(ride.from + (ride.to - ride.from) * partial);
	}

	/** Puts them where they stood, turned this far about the pivot, at rest. */
	private void place(double degrees) {
		if (!(SubLevelContainer.getContainer(level) instanceof ServerSubLevelContainer container))
			return;
		PhysicsPipeline pipeline = container.physicsSystem().getPipeline();
		double radians = Math.toRadians(degrees);
		double cos = Math.cos(radians), sin = Math.sin(radians);
		// clockwise seen from above is about -Y, taking +x to +z
		Quaterniond turn = new Quaterniond().rotationY(-radians);
		for (Rider rider : riders) {
			if (!(container.getSubLevel(rider.id()) instanceof ServerSubLevel subLevel) || subLevel.isRemoved())
				continue;
			Vector3d start = rider.start().position();
			double x = start.x - pivot.x, z = start.z - pivot.z;
			Vector3d position = new Vector3d(pivot.x + x * cos - z * sin, start.y, pivot.z + x * sin + z * cos);
			Quaterniond orientation = turn.mul(rider.start().orientation(), new Quaterniond());
			pipeline.teleport(subLevel, position, orientation);
			pipeline.resetVelocity(subLevel);
		}
	}

}
