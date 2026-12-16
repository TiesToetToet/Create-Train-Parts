package com.tiestoettoet.create_train_parts.compat.createaddition;

import java.util.HashSet;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import com.mrh0.createaddition.energy.IWireNode;
import com.mrh0.createaddition.energy.LocalNode;
import com.mrh0.createaddition.energy.WireType;
import com.mrh0.createaddition.energy.network.EnergyNetwork;
import com.mrh0.createaddition.energy.network.WireGraph;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryEnergy;
import com.tiestoettoet.create_train_parts.infrastructure.config.CTPServerConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;

/**
 * The Crafts & Additions wires at one of our blocks, kept the way its own
 * connectors keep them, so its wire spools, wire graph and renderer treat the
 * block like one of its connectors.
 */
final class WireNodeState {

	static final int NODES = 4;

	private final SmartBlockEntity be;
	private final IWireNode self;
	private final LocalNode[] localNodes = new LocalNode[NODES];
	private final IWireNode[] nodeCache = new IWireNode[NODES];
	private final Set<LocalNode> wireCache = new HashSet<>();
	@Nullable
	private EnergyNetwork network;

	<T extends SmartBlockEntity & IWireNode> WireNodeState(T be) {
		this.be = be;
		this.self = be;
	}

	private Level level() {
		return be.getLevel();
	}

	@Nullable
	IWireNode getWireNode(int index) {
		return IWireNode.getWireNodeFrom(index, self, localNodes, nodeCache, level());
	}

	@Nullable
	LocalNode getLocalNode(int index) {
		return localNodes[index];
	}

	void setNode(int index, int other, BlockPos pos, WireType type) {
		localNodes[index] = new LocalNode(be, index, other, type, pos);
		be.notifyUpdate();
		WireGraph.nodeChanged(level(), self);
	}

	void removeNode(int index, boolean dropWire) {
		LocalNode old = localNodes[index];
		localNodes[index] = null;
		nodeCache[index] = null;
		invalidateNodeCache();
		be.notifyUpdate();
		WireGraph.nodeChanged(level(), self);
		// the wire drops next tick
		if (dropWire && old != null)
			wireCache.add(old);
	}

	void invalidateNodeCache() {
		for (int i = 0; i < NODES; i++)
			nodeCache[i] = null;
	}

	void setNetwork(EnergyNetwork network) {
		this.network = network;
	}

	@Nullable
	EnergyNetwork getNetwork() {
		return network;
	}

	void tick() {
		Level level = level();
		if (level == null || !level.isLoaded(be.getBlockPos()))
			return;
		if (!wireCache.isEmpty() && !be.isRemoved())
			self.handleWireCache(level, wireCache);
		if (!level.isClientSide())
			self.awakeNetwork(level);
	}

	private static int transfer() {
		return CTPServerConfig.CATENARY_ENERGY_TRANSFER.get();
	}

	/** Moves energy from the store out into the wires' network. */
	void pushFrom(CatenaryEnergy energy) {
		if (network == null || !network.isValid())
			return;
		int pushed = energy.extractEnergy(network.push(transfer(), true), false);
		network.push(pushed);
	}

	/** Fills the store from the wires' network. */
	void pullInto(CatenaryEnergy energy) {
		if (network == null || !network.isValid())
			return;
		int wanted = energy.receiveEnergy(transfer(), true);
		if (wanted <= 0)
			return;
		energy.receiveEnergy(network.pull(network.demand(wanted)), false);
	}

	void onLoad() {
		WireGraph.nodeLoaded(level(), self);
	}

	void invalidate() {
		WireGraph.nodeUnloaded(level(), self);
	}

	/** The block is gone: lets go of its wires, dropping them, like a connector does. */
	void remove() {
		Level level = level();
		if (level == null || level.isClientSide())
			return;
		for (int i = 0; i < NODES; i++) {
			LocalNode localNode = localNodes[i];
			if (localNode == null)
				continue;
			IWireNode otherNode = getWireNode(i);
			if (otherNode == null) {
				// the other end is unloaded and lets go when it loads, so the wire drops here
				if (!localNode.isInvalid())
					self.dropWire(level, localNode);
				continue;
			}
			int ourNode = localNode.getOtherIndex();
			LocalNode otherLocal = otherNode.getLocalNode(ourNode);
			if (otherLocal == null || !otherLocal.getPos().equals(be.getBlockPos()))
				continue;
			if (localNode.isInvalid())
				otherNode.removeNode(ourNode);
			else
				otherNode.removeNode(ourNode, true);
		}
		invalidateNodeCache();
		WireGraph.nodeRemoved(level, self);
	}

	void write(CompoundTag tag) {
		ListTag nodes = new ListTag();
		for (LocalNode localNode : localNodes) {
			if (localNode == null)
				continue;
			CompoundTag entry = new CompoundTag();
			localNode.write(entry);
			nodes.add(entry);
		}
		tag.put(LocalNode.NODES, nodes);
	}

	void read(CompoundTag tag, boolean clientPacket) {
		for (int i = 0; i < NODES; i++)
			localNodes[i] = null;
		invalidateNodeCache();
		for (Tag element : tag.getList(LocalNode.NODES, Tag.TAG_COMPOUND)) {
			LocalNode localNode = new LocalNode(be, (CompoundTag) element);
			if (localNode.getIndex() >= 0 && localNode.getIndex() < NODES)
				localNodes[localNode.getIndex()] = localNode;
		}
		// only when already in the level; on chunk load onLoad registers it instead
		if (!clientPacket && level() != null)
			WireGraph.nodeChanged(level(), self);
	}

}
