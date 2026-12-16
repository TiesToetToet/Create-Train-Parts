package com.tiestoettoet.create_train_parts.content.trains.accumulator;

import java.util.ArrayList;
import java.util.List;

import com.google.common.collect.Lists;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryEnergy;
import com.tiestoettoet.create_train_parts.infrastructure.config.CTPServerConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraft.world.level.block.state.BlockState;

/** Stores energy (FE), taken in and given out through any side, like an accumulator. */
public class TrainAccumulatorBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {

	public final CatenaryEnergy energy = new CatenaryEnergy(true, this::energyChanged,
		() -> CTPServerConfig.orDefault(CTPServerConfig.ACCUMULATOR_CAPACITY),
		() -> CTPServerConfig.orDefault(CTPServerConfig.ACCUMULATOR_TRANSFER));
	private boolean sync;
	private int lastSignal = -1;

	public TrainAccumulatorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide)
			return;
		if (level.getGameTime() % 10 == 0)
			fixJoins();
		settleDown();
		if (level.getGameTime() % 10 != 0)
			return;
		if (sync) {
			sync = false;
			sendData();
		}
		// a comparator reads the whole stack, so check even when this block didn't change
		int signal = getBlockState().getAnalogOutputSignal(level, worldPosition);
		if (signal != lastSignal) {
			lastSignal = signal;
			level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
		}
	}

	/**
	 * A stack of accumulators fills like a tank: energy settles into the
	 * lowest block that isn't full, so taking the top one off keeps the charge.
	 */
	private void settleDown() {
		if (!getBlockState().getValue(TrainAccumulatorBlock.DOWN)
			|| !(level.getBlockEntity(worldPosition.below()) instanceof TrainAccumulatorBlockEntity below))
			return;
		int space = below.energy.getMaxEnergyStored() - below.energy.getEnergyStored();
		if (space > 0 && energy.getEnergyStored() > 0)
			below.energy.generate(energy.consume(space));
	}

	/** Repairs the joins if a neighbour change was missed, so the stack always shows the right models. */
	private void fixJoins() {
		BlockState state = getBlockState();
		BlockState fixed = state
			.setValue(TrainAccumulatorBlock.UP, level.getBlockState(worldPosition.above()).getBlock() instanceof TrainAccumulatorBlock)
			.setValue(TrainAccumulatorBlock.DOWN, level.getBlockState(worldPosition.below()).getBlock() instanceof TrainAccumulatorBlock);
		if (fixed != state)
			level.setBlock(worldPosition, fixed, Block.UPDATE_ALL);
	}

	/** The accumulators of this one's stack, from the bottom up. */
	public static List<TrainAccumulatorBlockEntity> stack(Level level, BlockPos pos) {
		BlockPos bottom = pos;
		while (joined(level, bottom, Direction.DOWN))
			bottom = bottom.below();
		List<TrainAccumulatorBlockEntity> parts = new ArrayList<>();
		for (BlockPos at = bottom; level.getBlockEntity(at) instanceof TrainAccumulatorBlockEntity part; at = at.above()) {
			parts.add(part);
			if (!joined(level, at, Direction.UP))
				break;
		}
		return parts;
	}

	private static boolean joined(Level level, BlockPos pos, Direction side) {
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof TrainAccumulatorBlock
			&& state.getValue(side == Direction.UP ? TrainAccumulatorBlock.UP : TrainAccumulatorBlock.DOWN)
			&& level.getBlockEntity(pos.relative(side)) instanceof TrainAccumulatorBlockEntity;
	}

	/**
	 * The whole stack as one battery, offered on every side of every block:
	 * it fills from the bottom up and empties from the top down.
	 */
	public final IEnergyStorage stackEnergy = new IEnergyStorage() {
		private List<TrainAccumulatorBlockEntity> parts() {
			return level == null ? List.of(TrainAccumulatorBlockEntity.this) : stack(level, worldPosition);
		}

		@Override
		public int receiveEnergy(int amount, boolean simulate) {
			int received = 0;
			for (TrainAccumulatorBlockEntity part : parts())
				received += part.energy.receiveEnergy(amount - received, simulate);
			return received;
		}

		@Override
		public int extractEnergy(int amount, boolean simulate) {
			int extracted = 0;
			for (TrainAccumulatorBlockEntity part : Lists.reverse(parts()))
				extracted += part.energy.extractEnergy(amount - extracted, simulate);
			return extracted;
		}

		@Override
		public int getEnergyStored() {
			long sum = 0;
			for (TrainAccumulatorBlockEntity part : parts())
				sum += part.energy.getEnergyStored();
			return (int) Math.min(Integer.MAX_VALUE, sum);
		}

		@Override
		public int getMaxEnergyStored() {
			long sum = 0;
			for (TrainAccumulatorBlockEntity part : parts())
				sum += part.energy.getMaxEnergyStored();
			return (int) Math.min(Integer.MAX_VALUE, sum);
		}

		@Override
		public boolean canExtract() {
			return true;
		}

		@Override
		public boolean canReceive() {
			return true;
		}
	};

	private void energyChanged() {
		setChanged();
		sync = true;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CatenaryEnergy.addGoggleInfo(stackEnergy, tooltip);
		return stackEnergy.getEnergyStored() > 0;
	}

	@Override
	protected void write(CompoundTag tag, boolean clientPacket) {
		super.write(tag, clientPacket);
		energy.write(tag);
	}

	@Override
	protected void read(CompoundTag tag, boolean clientPacket) {
		super.read(tag, clientPacket);
		energy.read(tag);
	}

	/** Other mods reach the whole stack's energy through Forge's capability. */
	private final LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> stackEnergy);

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
		if (capability == ForgeCapabilities.ENERGY)
			return energyCapability.cast();
		return super.getCapability(capability, side);
	}

	@Override
	public void invalidateCaps() {
		super.invalidateCaps();
		energyCapability.invalidate();
	}

}
