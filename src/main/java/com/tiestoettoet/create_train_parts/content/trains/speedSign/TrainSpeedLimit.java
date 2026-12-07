package com.tiestoettoet.create_train_parts.content.trains.speedSign;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/**
 * The speed limits a train is under. A limit starts when the front of the
 * train passes its sign and lasts until the back of the train has passed the
 * next sign, so the whole train keeps to it. All values are kilo-blocks per hour,
 * 0 means no limit.
 */
public class TrainSpeedLimit {

	private record Passed(UUID sign, int limit) {}

	/** Which way the train was last moving, 1 or -1, 0 before it moved. */
	private int direction;
	/** The limit where the back of the train is. */
	private int tailLimit;
	/** Signs the front has passed but the back has not, oldest first. */
	private final Deque<Passed> ahead = new ArrayDeque<>();

	/**
	 * Signs only apply in one direction, so a train that reverses forgets
	 * its limits until it passes a sign facing its new way.
	 */
	public void moving(double speed) {
		int now = (int) Math.signum(speed);
		if (now == 0 || now == direction)
			return;
		if (direction != 0) {
			tailLimit = 0;
			ahead.clear();
		}
		direction = now;
	}

	public void frontPassed(SpeedSignPoint sign) {
		ahead.addLast(new Passed(sign.getId(), sign.getLimit()));
	}

	public void backPassed(SpeedSignPoint sign) {
		for (Iterator<Passed> it = ahead.iterator(); it.hasNext();) {
			if (it.next().sign().equals(sign.getId())) {
				while (!ahead.peekFirst().sign().equals(sign.getId()))
					ahead.removeFirst();
				ahead.removeFirst();
				break;
			}
		}
		tailLimit = sign.getLimit();
	}

	/** The lowest limit anywhere along the train, 0 if there is none. */
	public int current() {
		int lowest = tailLimit;
		for (Passed passed : ahead)
			lowest = lowest(lowest, passed.limit());
		return lowest;
	}

	private static int lowest(int a, int b) {
		if (a == 0)
			return b;
		if (b == 0)
			return a;
		return Math.min(a, b);
	}

	public CompoundTag write() {
		CompoundTag tag = new CompoundTag();
		tag.putInt("Direction", direction);
		tag.putInt("Tail", tailLimit);
		ListTag list = new ListTag();
		for (Passed passed : ahead) {
			CompoundTag entry = new CompoundTag();
			entry.putUUID("Sign", passed.sign());
			entry.putInt("Limit", passed.limit());
			list.add(entry);
		}
		tag.put("Ahead", list);
		return tag;
	}

	public void read(CompoundTag tag) {
		direction = tag.getInt("Direction");
		tailLimit = tag.getInt("Tail");
		ahead.clear();
		for (Tag entry : tag.getList("Ahead", Tag.TAG_COMPOUND)) {
			CompoundTag compound = (CompoundTag) entry;
			ahead.addLast(new Passed(compound.getUUID("Sign"), compound.getInt("Limit")));
		}
	}

}
