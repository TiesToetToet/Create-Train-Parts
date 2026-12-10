package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/**
 * Makes a block entity a point wires attach to: a connector or a generator.
 * The server keeps the wires in {@link CatenaryNetwork}; this copies the ones
 * at this block to the client so it can draw them.
 */
public class CatenaryNodeBehaviour extends BlockEntityBehaviour {

	public static final BehaviourType<CatenaryNodeBehaviour> TYPE = new BehaviourType<>();

	public record Connection(BlockPos other, Vec3 attach, boolean generator) {}

	private final boolean generator;
	private final Supplier<Vec3> attachPoint;
	private Vec3 registeredAttach;
	private List<Connection> connections = List.of();
	private boolean live;

	public CatenaryNodeBehaviour(SmartBlockEntity be, boolean generator, Supplier<Vec3> attachPoint) {
		super(be);
		this.generator = generator;
		this.attachPoint = attachPoint;
	}

	@Override
	public BehaviourType<?> getType() {
		return TYPE;
	}

	public boolean isGenerator() {
		return generator;
	}

	public Vec3 getAttachPoint() {
		return attachPoint.get();
	}

	public List<Connection> getConnections() {
		return connections;
	}

	public boolean isLive() {
		return live;
	}

	@Override
	public void initialize() {
		super.initialize();
		Level level = getWorld();
		if (level.isClientSide) {
			ClientCatenary.add(this);
			return;
		}
		registeredAttach = getAttachPoint();
		CatenaryNetwork network = CatenaryNetwork.get((ServerLevel) level);
		network.putNode(getPos(), generator, registeredAttach);
		pull(network);
	}

	@Override
	public void tick() {
		super.tick();
		Level level = getWorld();
		if (level.isClientSide || registeredAttach == null)
			return;
		// the block changed in a way that moved its attach point
		Vec3 attach = getAttachPoint();
		if (!attach.equals(registeredAttach)) {
			registeredAttach = attach;
			CatenaryNetwork.get((ServerLevel) level).putNode(getPos(), generator, attach);
		}
	}

	@Override
	public void unload() {
		super.unload();
		if (getWorld().isClientSide)
			ClientCatenary.remove(this);
	}

	@Override
	public void destroy() {
		super.destroy();
		Level level = getWorld();
		if (level.isClientSide) {
			ClientCatenary.remove(this);
			return;
		}
		int wires = CatenaryNetwork.get((ServerLevel) level).removeNode(getPos());
		if (wires > 0)
			Block.popResource(level, getPos(), new ItemStack(CatenaryFeature.CATENARY_WIRE.get(), wires));
	}

	private void pull(CatenaryNetwork network) {
		connections = network.connectionsOf(getPos());
		live = network.isLive(getPos());
		blockEntity.sendData();
	}

	/** Called by the network when wires or power at this block changed. */
	static void refresh(ServerLevel level, BlockPos pos) {
		CatenaryNodeBehaviour behaviour = BlockEntityBehaviour.get(level, pos, TYPE);
		if (behaviour != null)
			behaviour.pull(CatenaryNetwork.get(level));
	}

	/** The wires this connector draws: one end of each, so none is drawn twice. */
	public List<Wire> ownWires() {
		List<Wire> wires = new ArrayList<>();
		Vec3 attach = getAttachPoint();
		for (Connection connection : connections)
			if (connection.generator() || getPos().compareTo(connection.other()) < 0)
				wires.add(new Wire(attach, connection.attach(), connection.generator()));
		return wires;
	}

	@Override
	public void write(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(nbt, registries, clientPacket);
		if (!clientPacket)
			return;
		ListTag list = new ListTag();
		for (Connection connection : connections) {
			CompoundTag entry = new CompoundTag();
			entry.putLong("Pos", connection.other().asLong());
			entry.putDouble("X", connection.attach().x);
			entry.putDouble("Y", connection.attach().y);
			entry.putDouble("Z", connection.attach().z);
			entry.putBoolean("Generator", connection.generator());
			list.add(entry);
		}
		nbt.put("Wires", list);
		nbt.putBoolean("Live", live);
	}

	@Override
	public void read(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(nbt, registries, clientPacket);
		if (!clientPacket)
			return;
		List<Connection> read = new ArrayList<>();
		for (Tag element : nbt.getList("Wires", Tag.TAG_COMPOUND)) {
			CompoundTag entry = (CompoundTag) element;
			read.add(new Connection(BlockPos.of(entry.getLong("Pos")),
				new Vec3(entry.getDouble("X"), entry.getDouble("Y"), entry.getDouble("Z")),
				entry.getBoolean("Generator")));
		}
		connections = read;
		live = nbt.getBoolean("Live");
	}

}
