package com.tiestoettoet.create_train_parts.content.trains.turntable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Collections;

import javax.annotation.Nullable;

import com.simibubi.create.content.trains.entity.Carriage.DimensionalCarriageEntity;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The trains a track turntable is turning, one registry for the server and
 * one for the client. While a train is held, its track is lifted, so Create
 * has detached it from the graph and keeps its carriages still; they are
 * drawn and placed turned about the turntable instead, see
 * {@link #turn(DimensionalCarriageEntity, CarriageContraptionEntity)}.
 */
public final class TurntableHolds {

	/**
	 * One held train: the point it turns about and how far it has turned, in
	 * degrees, clockwise seen from above.
	 */
	public static final class Hold {
		final Vec3 center;
		float angle;
		/**
		 * Client only: the turn is over on the server, which is putting the
		 * train back on its track. Each carriage keeps being turned until its
		 * new position arrives, so it does not jump back for a moment.
		 */
		boolean releasing;
		int releaseTicks;
		final Map<Integer, Vec3> anchors = new HashMap<>();
		/** Client only: the carriages turned with it this tick, whose bogeys turn too. */
		final Set<Integer> turned = new java.util.HashSet<>();

		Hold(Vec3 center) {
			this.center = center;
		}
	}

	private static final Map<UUID, Hold> SERVER = new HashMap<>();
	private static final Map<UUID, Hold> CLIENT = new HashMap<>();
	/**
	 * The client's turning turntables, moved on at the very start of each
	 * client tick, so the carriages, which tick before block entities, turn
	 * with the same angle as the track drawn under them.
	 */
	private static final Set<TrackTurntableBlockEntity> CLIENT_TABLES = Collections.newSetFromMap(new WeakHashMap<>());

	/** How long the client waits at most for a released train's new position. */
	private static final int RELEASE_TICKS = 40;

	private TurntableHolds() {}

	private static Map<UUID, Hold> sided(boolean client) {
		return client ? CLIENT : SERVER;
	}

	public static Hold hold(boolean client, UUID train, Vec3 center) {
		Hold hold = sided(client).computeIfAbsent(train, id -> new Hold(center));
		hold.releasing = false;
		if (client)
			ClientTrains.keepOnTrack(train);
		return hold;
	}

	/** Whether a train is held or, on the client, still being let go. */
	public static boolean hasHold(boolean client, UUID train) {
		return sided(client).containsKey(train);
	}

	/** Whether the client is waiting for a released train's new position. */
	public static boolean isReleasing(UUID train) {
		Hold hold = CLIENT.get(train);
		return hold != null && hold.releasing;
	}

	static void addClientTable(TrackTurntableBlockEntity table) {
		CLIENT_TABLES.add(table);
	}

	static void removeClientTable(TrackTurntableBlockEntity table) {
		CLIENT_TABLES.remove(table);
	}

	/** Moves the client's turntables on, before anything else ticks. */
	public static void clientPreTick() {
		for (TrackTurntableBlockEntity table : CLIENT_TABLES.toArray(TrackTurntableBlockEntity[]::new))
			if (table.isRemoved())
				CLIENT_TABLES.remove(table);
			else
				table.clientAdvance();
	}

	public static void setAngle(boolean client, UUID train, float angle) {
		Hold hold = sided(client).get(train);
		if (hold != null)
			hold.angle = angle;
	}

	public static void release(boolean client, UUID train, float finalAngle) {
		if (!client) {
			SERVER.remove(train);
			return;
		}
		Hold hold = CLIENT.get(train);
		if (hold == null)
			return;
		hold.angle = finalAngle;
		hold.releasing = true;
		hold.releaseTicks = RELEASE_TICKS;
	}

	public static boolean isHeld(boolean client, UUID train) {
		Hold hold = sided(client).get(train);
		return hold != null && !hold.releasing;
	}

	/** Counts down the client's released trains, in case their new position never came. */
	public static void clientTick() {
		CLIENT.values().removeIf(hold -> hold.releasing && --hold.releaseTicks <= 0);
	}

	/**
	 * After Create has lined a carriage up with its bogeys, turns it about the
	 * turntable holding its train. Worked out from the bogeys every time, so
	 * it does not add up when called more than once a tick.
	 */
	public static void turn(DimensionalCarriageEntity dce, CarriageContraptionEntity entity) {
		Train train = entity.getCarriage() == null ? null : entity.getCarriage().train;
		if (train == null || dce.positionAnchor == null || dce.rotationAnchors.either(a -> a == null))
			return;
		boolean client = entity.level().isClientSide();
		Hold hold = sided(client).get(train.id);
		if (hold == null)
			return;

		Vec3 anchor = dce.positionAnchor;
		if (client) {
			if (!hold.releasing)
				hold.anchors.put(entity.getId(), anchor);
			// moved on its own: the server has put it back on the track
			else {
				Vec3 held = hold.anchors.get(entity.getId());
				if (held == null || held.distanceToSqr(anchor) > 1e-4) {
					hold.turned.remove(entity.getId());
					return;
				}
			}
			hold.turned.add(entity.getId());
		}

		Vec3 first = dce.rotationAnchors.getFirst();
		Vec3 second = dce.rotationAnchors.getSecond();
		double yaw = Mth.atan2(first.z - second.z, first.x - second.x) * 180 / Math.PI + 180;
		entity.setPos(rotate(anchor, hold.center, hold.angle));
		entity.yaw = (float) Mth.wrapDegrees(yaw + hold.angle);
		if (entity.yaw < 0)
			entity.yaw += 360;
		if (entity.firstPositionUpdate) {
			entity.xo = entity.getX();
			entity.yo = entity.getY();
			entity.zo = entity.getZ();
			entity.prevYaw = entity.yaw;
		}
	}

	/**
	 * How far a carriage's bogeys are to be turned, on the client: they are
	 * lined up with their wheels on the track, which stays where it was while
	 * held, so they turn with the carriage by hand.
	 */
	public static float bogeyTurn(CarriageContraptionEntity entity) {
		Train train = entity.getCarriage() == null ? null : entity.getCarriage().train;
		Hold hold = train == null ? null : CLIENT.get(train.id);
		return hold != null && hold.turned.contains(entity.getId()) ? hold.angle : 0;
	}

	/**
	 * Turns a point about the center, clockwise seen from above. A quarter
	 * turn takes x, z to -z, x, as {@link net.minecraft.world.level.block.Rotation#CLOCKWISE_90} does.
	 */
	public static Vec3 rotate(Vec3 point, Vec3 center, double degrees) {
		double rad = Math.toRadians(degrees);
		double cos = Math.cos(rad), sin = Math.sin(rad);
		double x = point.x - center.x, z = point.z - center.z;
		return new Vec3(center.x + x * cos - z * sin, point.y, center.z + x * sin + z * cos);
	}

	@Nullable
	static Hold get(boolean client, UUID train) {
		return sided(client).get(train);
	}

}
