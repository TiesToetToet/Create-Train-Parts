package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.util.List;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.tiestoettoet.create_train_parts.content.trains.accumulator.TrainAccumulatorBlockEntity;
import com.tiestoettoet.create_train_parts.infrastructure.config.CTPServerConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;

public class CatenaryConnectorBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {

	public CatenaryNodeBehaviour node;
	/** Energy fed in by other mods, like Create Crafts & Additions' wires, or by an accumulator it stands on; it powers the wire at full voltage. */
	public final CatenaryEnergy energy = new CatenaryEnergy(false, this::energyChanged);
	private boolean energySync, powering, checked;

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

	public CatenaryConnectorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		behaviours.add(node = new CatenaryNodeBehaviour(this, false,
			() -> CatenaryConnectorBlock.attachPoint(worldPosition, getBlockState())));
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide)
			return;
		CatenaryNetwork network = CatenaryNetwork.get((ServerLevel) level);
		boolean wasPowering = powering;
		powering = energy.power(network.loadShare(worldPosition, level.getGameTime()));
		// only tell the network when it changes, or when it starts, so plain connectors cost nothing
		if (powering || wasPowering || !checked)
			network.setSource(worldPosition, powering, powering ? 1 : 0);
		checked = true;
		exchangeWithAccumulator(network);
		if (energySync && level.getGameTime() % 10 == 0) {
			energySync = false;
			sendData();
		}
	}

	/**
	 * Mounted on a placed accumulator, the connector makes its stack a buffer:
	 * while something else powers the wire, the stack charges from it; when
	 * nothing else does, the stack feeds the connector, which powers the wire.
	 */
	private void exchangeWithAccumulator(CatenaryNetwork network) {
		BlockPos support = worldPosition.relative(getBlockState().getValue(CatenaryConnectorBlock.FACING).getOpposite());
		if (!(level.getBlockEntity(support) instanceof TrainAccumulatorBlockEntity accumulator))
			return;
		int transfer = CTPServerConfig.orDefault(CTPServerConfig.ACCUMULATOR_TRANSFER);
		if (network.poweredByOthers(worldPosition)) {
			int wanted = accumulator.stackEnergy.receiveEnergy(transfer, true);
			double perUnit = CTPServerConfig.ENERGY_PER_STRESS_UNIT.get();
			// the charge loads the wire's generators like a train does
			if (wanted > 0 && perUnit > 0 && network.addLoad(worldPosition, wanted / perUnit, level.getGameTime()))
				accumulator.stackEnergy.receiveEnergy(wanted, false);
			return;
		}
		int room = energy.receiveEnergy(transfer, true);
		if (room > 0)
			energy.receiveEnergy(accumulator.stackEnergy.extractEnergy(room, false), false);
	}

	private void energyChanged() {
		setChanged();
		energySync = true;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		if (energy.getEnergyStored() <= 0)
			return false;
		CatenaryEnergy.addGoggleInfo(energy, tooltip);
		return true;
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
		if (clientPacket)
			invalidateRenderBoundingBox();
	}

	/** Covers every wire this connector draws. */
	@Override
	protected AABB createRenderBoundingBox() {
		AABB box = new AABB(worldPosition).inflate(1);
		if (node != null)
			for (CatenaryNodeBehaviour.Connection connection : node.getConnections())
				box = box.minmax(new AABB(connection.attach(), connection.attach()).inflate(1));
		return box;
	}

}
