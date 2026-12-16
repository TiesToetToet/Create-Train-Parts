package com.tiestoettoet.create_train_parts.content.trains.accumulator;

import java.util.Map;

import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.trains.entity.Train;
import com.tiestoettoet.create_train_parts.infrastructure.config.CTPServerConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

/**
 * The accumulators a train carries, pooled into one store. Under a live wire
 * they charge; away from one they drive the train, slower than the wire does
 * and at a higher cost; rolling out puts some of the energy back, but braking
 * against the direction of travel doesn't. The pool goes back into the blocks,
 * evenly, when the train is taken apart.
 */
public class TrainBattery {

	public enum Mode { IDLE, CHARGING, DISCHARGING, REGENERATING }

	/** Every accumulator block on the train, and those that count toward its capacity. */
	private int accumulators, counted, stacks;
	private long energy;
	private Mode mode = Mode.IDLE;
	private boolean powering;
	private float lastSpeed;

	/**
	 * Accumulator blocks that count. The configured maximum limits stacks, not
	 * blocks: a stack is one battery, as tall as it is built.
	 */
	public int accumulators() {
		return counted;
	}

	public long capacity() {
		return (long) accumulators() * CTPServerConfig.ACCUMULATOR_CAPACITY.get();
	}

	public long energy() {
		return Math.min(energy, capacity());
	}

	public Mode mode() {
		return mode;
	}

	/** Whether the accumulators drive the train this tick. */
	public boolean powering() {
		return powering;
	}

	/** Takes over the accumulators counted while a train was assembled. */
	public void takeFrom(TrainBattery assembled) {
		accumulators = assembled.accumulators;
		counted = assembled.counted;
		stacks = assembled.stacks;
		energy = assembled.energy;
	}

	/** Counts a carriage's accumulators, stack by stack, and the energy they hold. */
	public void add(Contraption contraption) {
		Map<BlockPos, StructureBlockInfo> blocks = contraption.getBlocks();
		for (StructureBlockInfo info : blocks.values()) {
			if (!isAccumulator(info))
				continue;
			accumulators++;
			if (info.nbt() != null)
				energy += info.nbt().getInt("Energy");
			if (isAccumulator(blocks.get(info.pos().below())))
				continue;
			// the bottom of a stack: count the whole stack, while stacks may still count
			if (stacks >= CTPServerConfig.MAX_ACCUMULATORS_PER_TRAIN.get())
				continue;
			stacks++;
			for (BlockPos pos = info.pos(); isAccumulator(blocks.get(pos)); pos = pos.above())
				counted++;
		}
	}

	private static boolean isAccumulator(StructureBlockInfo info) {
		return info != null && info.state().getBlock() instanceof TrainAccumulatorBlock;
	}

	/** The energy one accumulator gets back when the train is taken apart: an even share. */
	public int share() {
		return accumulators == 0 ? 0 : (int) Math.min(Integer.MAX_VALUE, energy() / accumulators);
	}

	/** How much the accumulators want to charge this tick, in energy. */
	public int chargeWanted() {
		long room = capacity() - energy();
		return (int) Math.max(0, Math.min(room, (long) accumulators() * CTPServerConfig.ACCUMULATOR_CHARGE_RATE.get()));
	}

	/**
	 * Runs once a tick on the server, before the train moves.
	 *
	 * @param wire whether a pantograph touches a live wire
	 */
	public void tick(Train train, boolean wire) {
		if (accumulators == 0) {
			mode = Mode.IDLE;
			powering = false;
			return;
		}
		double perUnit = CTPServerConfig.ENERGY_PER_STRESS_UNIT.get() * CTPServerConfig.BATTERY_DRAIN_MULTIPLIER.get();
		float speed = (float) Math.abs(train.speed);
		mode = Mode.IDLE;

		// rolling out puts back a share of what reaching the speed cost; braking, driving against the
		// direction of travel, is done by friction brakes and gives nothing back
		float slowed = lastSpeed - speed;
		lastSpeed = speed;
		float accel = (float) (CTPServerConfig.BATTERY_TRAIN_ACCELERATION.get() / 400);
		boolean braking = train.targetSpeed != 0 && Math.signum(train.targetSpeed) != Math.signum(train.speed);
		if (slowed > 1e-5 && accel > 0 && !braking && !train.derailed) {
			// no more than a hard brake: crashes and sudden stops don't count
			slowed = Math.min(slowed, accel * 3);
			double costPerSpeed = CTPServerConfig.ELECTRIC_TRAIN_LOAD_ACCELERATING.get() * perUnit / accel;
			long regained = (long) (slowed * costPerSpeed * CTPServerConfig.REGENERATIVE_BRAKING.get());
			if (regained > 0 && energy() < capacity()) {
				energy = Math.min(capacity(), energy() + regained);
				mode = Mode.REGENERATING;
			}
		}

		// on the wire the accumulators charge, which the pantograph adds to the wire's load
		if (wire) {
			powering = false;
			int charge = chargeWanted();
			if (charge > 0) {
				energy = energy() + charge;
				if (mode == Mode.IDLE)
					mode = Mode.CHARGING;
			}
			return;
		}

		// off it, they drive the train while they last
		if (energy() <= 0) {
			powering = false;
			return;
		}
		powering = true;
		double load = Math.abs(train.targetSpeed) > speed + 1e-4 ? CTPServerConfig.ELECTRIC_TRAIN_LOAD_ACCELERATING.get()
			: speed > 1e-3 ? CTPServerConfig.ELECTRIC_TRAIN_LOAD_CRUISING.get() : 0;
		long used = (long) Math.ceil(load * perUnit);
		if (used > 0) {
			energy = Math.max(0, energy() - used);
			if (mode == Mode.IDLE)
				mode = Mode.DISCHARGING;
		}
	}

	public void write(CompoundTag tag) {
		CompoundTag battery = new CompoundTag();
		battery.putInt("Accumulators", accumulators);
		battery.putInt("Counted", counted);
		battery.putInt("Stacks", stacks);
		battery.putLong("Energy", energy);
		tag.put("CreateTrainPartsBattery", battery);
	}

	public void read(CompoundTag tag) {
		CompoundTag battery = tag.getCompound("CreateTrainPartsBattery");
		accumulators = battery.getInt("Accumulators");
		// trains saved before stacks counted: every block counted, up to the maximum
		counted = battery.contains("Counted") ? battery.getInt("Counted")
			: Math.min(accumulators, CTPServerConfig.MAX_ACCUMULATORS_PER_TRAIN.get());
		stacks = battery.getInt("Stacks");
		energy = battery.getLong("Energy");
	}

}
