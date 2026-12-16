package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.util.List;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import com.simibubi.create.foundation.utility.CreateLang;
import com.tiestoettoet.create_train_parts.foundation.utility.CreateTrainPartsLang;
import com.tiestoettoet.create_train_parts.infrastructure.config.CTPServerConfig;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class CatenaryGeneratorBlockEntity extends KineticBlockEntity {

	/** Slowest speed, in rpm, that still powers the wire. */
	public static final float MIN_SPEED = 16;

	/** How long a generator stays off after trains overstressed it, in ticks. */
	public static final int TRIP_TICKS = 100;

	public CatenaryNodeBehaviour node;
	private int tripped;
	/** Energy for other mods, made while it turns, or fed in to power the wire without rotation. */
	public final CatenaryEnergy energy = new CatenaryEnergy(true, this::energyChanged);
	private boolean energySync;

	/** Other mods reach the energy through Forge's capability. */
	private final LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> energy);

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
	/** The voltage it powers the wire with, a share of full voltage; 0 when off. */
	private float sourceVoltage;
	/** The trains' load, smoothed, and the part of it last added to the stress, in stress units. */
	private double trainLoad;
	private float appliedLoad;

	public CatenaryGeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** Blue sparks around the axle while it turns fast enough, more the faster it spins. */
	private void sparkInside() {
		float speed = Math.abs(getSpeed());
		if (speed < MIN_SPEED || isOverStressed())
			return;
		RandomSource random = level.random;
		// one or two a tick at the slowest, up to about six at full speed
		int count = 1 + random.nextInt(2) + (int) (random.nextFloat() * speed / 64);
		Axis axis = getBlockState().getValue(CatenaryGeneratorBlock.HORIZONTAL_FACING).getAxis();
		Vec3 centre = Vec3.atCenterOf(worldPosition);
		for (int i = 0; i < count; i++) {
			double along = (random.nextDouble() - .5) * 10 / 16;
			double turn = random.nextDouble() * Math.PI * 2;
			double radius = (1.5 + random.nextDouble() * 3) / 16;
			double across = Math.cos(turn) * radius;
			double up = Math.sin(turn) * radius;
			Vec3 pos = axis == Axis.X ? centre.add(along, up, across) : centre.add(across, up, along);
			PantographSparks.spawn(pos, new Vec3((random.nextDouble() - .5) * .05, (random.nextDouble() - .5) * .05,
				(random.nextDouble() - .5) * .05));
		}
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		behaviours.add(node = new CatenaryNodeBehaviour(this, true,
			() -> CatenaryGeneratorBlock.attachPoint(worldPosition)));
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		if (level.isClientSide) {
			sparkInside();
			return;
		}

		// overstressed, it trips and stays off a while, so it doesn't flicker as trains lose and regain power
		float speed = Math.abs(getSpeed());
		if (isOverStressed())
			tripped = TRIP_TICKS;
		else if (tripped > 0)
			tripped--;
		boolean turning = speed >= MIN_SPEED && tripped == 0;

		// its share of the trains drawing power, eased in and out
		CatenaryNetwork network = CatenaryNetwork.get((ServerLevel) level);
		double share = network.loadShare(worldPosition, level.getGameTime());
		trainLoad += (share - trainLoad) * .1;
		if (share == 0 && trainLoad < 1)
			trainLoad = 0;

		// turning, rotation powers the wire and fills the store; else the store does, at full voltage
		boolean running;
		float voltage;
		if (turning) {
			energy.stopPowering();
			running = true;
			voltage = rotationVoltage(speed);
			energy.generate((int) (speed * CTPServerConfig.GENERATOR_ENERGY_PER_RPM.get()));
			pushEnergy();
		} else {
			running = energy.power(trainLoad);
			voltage = 1;
		}
		network.setSource(worldPosition, running, running ? voltage : 0);
		if (sourceVoltage != (running ? voltage : 0)) {
			sourceVoltage = running ? voltage : 0;
			energySync = true;
		}

		// turning, the trains' load is stress on the shaft
		float load = turning ? (float) trainLoad : 0;
		if (Math.abs(load - appliedLoad) >= 8 || load == 0 && appliedLoad != 0) {
			appliedLoad = load;
			if (hasNetwork())
				getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
			energySync = true;
		}
		if (energySync && level.getGameTime() % 10 == 0) {
			energySync = false;
			sendData();
		}
	}

	private static float rotationVoltage(float speed) {
		double full = CTPServerConfig.ELECTRIC_FULL_VOLTAGE_SPEED.get();
		return full <= 0 ? 1 : (float) Math.min(1, speed / full);
	}

	/** Hands made energy to the machines around it, but not to other catenary blocks. */
	private void pushEnergy() {
		for (Direction side : Direction.values()) {
			if (energy.getEnergyStored() <= 0)
				return;
			BlockPos neighbour = worldPosition.relative(side);
			if (level.getBlockEntity(neighbour) instanceof CatenaryGeneratorBlockEntity
				|| level.getBlockEntity(neighbour) instanceof CatenaryConnectorBlockEntity)
				continue;
			BlockEntity be = level.getBlockEntity(neighbour);
			IEnergyStorage target = be == null ? null
				: be.getCapability(ForgeCapabilities.ENERGY, side.getOpposite()).orElse(null);
			if (target == null || !target.canReceive())
				continue;
			int offered = energy.extractEnergy(Integer.MAX_VALUE, true);
			int taken = target.receiveEnergy(offered, false);
			energy.extractEnergy(taken, false);
		}
	}

	private void energyChanged() {
		setChanged();
		energySync = true;
	}

	@Override
	public float calculateStressApplied() {
		float impact = super.calculateStressApplied();
		float speed = Math.abs(getSpeed());
		if (speed > 0)
			impact += appliedLoad / speed;
		lastStressApplied = impact;
		return impact;
	}

	/** The voltage it powers the wire with, as a share of full voltage. */
	public float voltage() {
		return sourceVoltage;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		boolean added = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		CreateTrainPartsLang.translate("catenary.generator.voltage")
			.style(ChatFormatting.GRAY)
			.forGoggles(tooltip);
		CreateTrainPartsLang.number(Math.round(voltage() * 100))
			.text("%")
			.style(ChatFormatting.AQUA)
			.forGoggles(tooltip, 1);
		CatenaryEnergy.addGoggleInfo(energy, tooltip);
		if (appliedLoad > 0) {
			CreateTrainPartsLang.translate("catenary.generator.train_load")
				.style(ChatFormatting.GRAY)
				.forGoggles(tooltip);
			CreateTrainPartsLang.number(Math.round(appliedLoad))
				.space()
				.add(CreateLang.translate("generic.unit.stress"))
				.style(ChatFormatting.AQUA)
				.forGoggles(tooltip, 1);
		}
		return true;
	}

	@Override
	protected void write(CompoundTag compound, boolean clientPacket) {
		super.write(compound, clientPacket);
		energy.write(compound);
		if (clientPacket) {
			compound.putFloat("TrainLoad", appliedLoad);
			compound.putFloat("Voltage", sourceVoltage);
		}
	}

	@Override
	protected void read(CompoundTag compound, boolean clientPacket) {
		super.read(compound, clientPacket);
		energy.read(compound);
		if (clientPacket) {
			appliedLoad = compound.getFloat("TrainLoad");
			sourceVoltage = compound.getFloat("Voltage");
		}
	}

}
