package com.tiestoettoet.create_train_parts.compat.createaddition;

import org.jetbrains.annotations.Nullable;

import com.mrh0.createaddition.blocks.connector.ConnectorType;
import com.mrh0.createaddition.config.CommonConfig;
import com.mrh0.createaddition.energy.IWireNode;
import com.mrh0.createaddition.energy.LocalNode;
import com.mrh0.createaddition.energy.WireType;
import com.mrh0.createaddition.energy.network.EnergyNetwork;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryConnectorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A catenary connector that Crafts & Additions wires attach to: energy from
 * their network powers the overhead wire.
 */
public class WiredConnectorBlockEntity extends CatenaryConnectorBlockEntity implements IWireNode {

	private final WireNodeState wires = new WireNodeState(this);

	public WiredConnectorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void tick() {
		super.tick();
		wires.tick();
		if (level == null || level.isClientSide())
			return;
		// it takes energy from the wires to power the overhead wire
		wires.pullInto(energy);
	}

	@Override
	public void onLoad() {
		super.onLoad();
		wires.onLoad();
	}

	@Override
	public void invalidate() {
		super.invalidate();
		wires.invalidate();
	}

	@Override
	public void remove() {
		super.remove();
		wires.remove();
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		wires.write(tag);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		wires.read(tag, clientPacket);
	}

	// ---- IWireNode

	@Override
	public int getNodeCount() {
		return WireNodeState.NODES;
	}

	@Override
	public @Nullable IWireNode getWireNode(int index) {
		return wires.getWireNode(index);
	}

	@Override
	public @Nullable LocalNode getLocalNode(int index) {
		return wires.getLocalNode(index);
	}

	@Override
	public void setNode(int index, int other, BlockPos pos, WireType type) {
		wires.setNode(index, other, pos, type);
	}

	@Override
	public void removeNode(int index, boolean dropWire) {
		wires.removeNode(index, dropWire);
	}

	/** Their wires attach where ours do. */
	@Override
	public Vec3 getNodeOffset(int index) {
		return node.getAttachPoint().subtract(Vec3.atCenterOf(worldPosition));
	}

	@Override
	public BlockPos getPos() {
		return worldPosition;
	}

	@Override
	public void invalidateNodeCache() {
		wires.invalidateNodeCache();
	}

	@Override
	public void setNetwork(int node, EnergyNetwork network) {
		wires.setNetwork(network);
	}

	@Override
	public EnergyNetwork getNetwork(int node) {
		return wires.getNetwork();
	}

	@Override
	public ConnectorType getConnectorType() {
		return ConnectorType.Small;
	}

	@Override
	public int getMaxWireLength() {
		return CommonConfig.SMALL_CONNECTOR_MAX_LENGTH.get();
	}

}
