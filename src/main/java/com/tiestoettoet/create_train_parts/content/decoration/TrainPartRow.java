package com.tiestoettoet.create_train_parts.content.decoration;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A row of train steps or slides placed side by side, which open, close and
 * respond to redstone together.
 */
public final class TrainPartRow {

	/** Rows longer than this are not followed any further. */
	private static final int MAX_LENGTH = 64;

	/**
	 * Whether the part at {@code otherPos} belongs to the same row as the one
	 * at {@code pos}.
	 */
	@FunctionalInterface
	public interface Joins {
		boolean test(Level level, BlockPos pos, BlockState state, BlockPos otherPos);
	}

	/**
	 * The properties a kind of part keeps its open state in.
	 */
	public record Properties(BooleanProperty open, BooleanProperty powered, BooleanProperty visible) {
	}

	private TrainPartRow() {
	}

	/**
	 * Every part in the row through {@code pos}, itself included.
	 */
	public static List<BlockPos> collect(Level level, BlockPos pos, Joins joins) {
		List<BlockPos> row = new ArrayList<>();
		row.add(pos);
		BlockState state = level.getBlockState(pos);
		if (!state.hasProperty(HorizontalDirectionalBlock.FACING))
			return row;

		Direction facing = state.getValue(HorizontalDirectionalBlock.FACING);
		for (Direction side : new Direction[] { facing.getClockWise(), facing.getCounterClockWise() }) {
			BlockPos current = pos;
			for (int i = 0; i < MAX_LENGTH; i++) {
				BlockPos next = current.relative(side);
				if (!level.isLoaded(next) || !joins.test(level, current, level.getBlockState(current), next))
					break;
				row.add(next);
				current = next;
			}
		}
		return row;
	}

	/**
	 * Opens or closes the whole row.
	 */
	public static void setOpen(Level level, List<BlockPos> row, boolean open, Properties properties,
		@Nullable Entity entity, int flags) {
		boolean opened = false;
		for (BlockPos pos : row) {
			BlockState state = level.getBlockState(pos);
			if (!state.hasProperty(properties.open()) || state.getValue(properties.open()) == open)
				continue;
			// once for the row; closing sounds as each part comes to rest
			if (open && !opened) {
				opened = true;
				playOpenSound(level, pos);
			}
			BlockState changed = state.setValue(properties.open(), open);
			// Open parts are drawn by their block entity until they close again
			if (open)
				changed = changed.setValue(properties.visible(), false);
			level.setBlock(pos, changed, flags);
			level.gameEvent(entity, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
		}
	}

	/** The sound of a train part starting to open; its closing sounds once it has slid shut. */
	public static void playOpenSound(Level level, BlockPos pos) {
		level.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, .5f,
			level.random.nextFloat() * .1f + .9f);
	}

	/**
	 * Applies redstone to the row. Power anywhere along it opens the whole row
	 * and losing it closes the row again, like a door. Parts opened by hand
	 * stay open while nothing changes.
	 */
	public static void updatePower(Level level, BlockPos pos, Joins joins, Properties properties) {
		List<BlockPos> row = collect(level, pos, joins);
		boolean powered = isPowered(level, row);
		if (powered == level.getBlockState(pos).getValue(properties.powered()))
			return;
		setPowered(level, row, powered, properties);
		setOpen(level, row, powered, properties, null, 2);
	}

	/**
	 * Brings a row back in line after it changed shape, for example when a
	 * part is placed between two rows. A row that is powered or partly open
	 * opens completely, so it never ends up half open.
	 */
	public static void sync(Level level, BlockPos pos, Joins joins, Properties properties) {
		List<BlockPos> row = collect(level, pos, joins);
		boolean powered = isPowered(level, row);
		setPowered(level, row, powered, properties);

		boolean anyOpen = powered;
		for (BlockPos member : row)
			anyOpen |= level.getBlockState(member).getValue(properties.open());
		if (anyOpen)
			setOpen(level, row, true, properties, null, 3);
	}

	private static boolean isPowered(Level level, List<BlockPos> row) {
		for (BlockPos member : row)
			if (level.hasNeighborSignal(member))
				return true;
		return false;
	}

	private static void setPowered(Level level, List<BlockPos> row, boolean powered, Properties properties) {
		for (BlockPos member : row) {
			BlockState state = level.getBlockState(member);
			if (state.hasProperty(properties.powered()) && state.getValue(properties.powered()) != powered)
				level.setBlock(member, state.setValue(properties.powered(), powered), 2);
		}
	}
}
