package com.tiestoettoet.create_train_parts.content.trains.accumulator;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** What this client last heard about the accumulators of the trains near it. */
public class TrainBatteryClient {

	/**
	 * How long an update counts, in milliseconds. The server sends one every
	 * few ticks to the driver, and every half second to everyone near a train.
	 */
	private static final long FRESH = 2000;

	private record Heard(TrainBatteryPacket packet, long at) {}

	private static final Map<UUID, Heard> HEARD = new ConcurrentHashMap<>();

	static void update(TrainBatteryPacket packet) {
		long now = System.currentTimeMillis();
		HEARD.put(packet.train(), new Heard(packet, now));
		HEARD.values().removeIf(heard -> now - heard.at() > FRESH * 10);
	}

	/** The latest state for this train, or null if there's none lately. */
	public static TrainBatteryPacket get(UUID train) {
		Heard heard = HEARD.get(train);
		if (heard == null || System.currentTimeMillis() - heard.at() > FRESH)
			return null;
		return heard.packet();
	}

	public static TrainBattery.Mode mode(TrainBatteryPacket packet) {
		TrainBattery.Mode[] modes = TrainBattery.Mode.values();
		return packet.mode() >= 0 && packet.mode() < modes.length ? modes[packet.mode()] : TrainBattery.Mode.IDLE;
	}

}
