package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/**
 * Every wire connector and generator in a dimension and the wires between them.
 * Kept apart from the blocks, so wires stay live and trains can find them
 * while chunks are unloaded.
 */
public class CatenaryNetwork extends SavedData {

	private static final String NAME = "create_train_parts_catenary";

	/** Longest wire, in blocks between attach points. */
	public static final double MAX_LENGTH = 32;

	private static class Node {
		boolean generator;
		Vec3 attach;
		/** Generators only: turning fast enough and not overstressed. */
		boolean running;
		final Set<BlockPos> links = new HashSet<>();
	}

	private final Map<BlockPos, Node> nodes = new HashMap<>();
	private Set<BlockPos> live = Set.of();
	/** Contact wires (arm to arm) by the chunks they pass over. */
	private Map<Long, List<Wire>> wiresByChunk;
	private ServerLevel level;

	public static CatenaryNetwork get(ServerLevel level) {
		CatenaryNetwork network = level.getDataStorage()
			.computeIfAbsent(new SavedData.Factory<>(CatenaryNetwork::new, CatenaryNetwork::load), NAME);
		network.level = level;
		return network;
	}

	// ---- changes, all made on the server thread

	/** Adds the node, or updates where its wire attaches. */
	public void putNode(BlockPos pos, boolean generator, Vec3 attach) {
		Node node = nodes.get(pos);
		if (node != null && node.generator == generator && node.attach.equals(attach))
			return;
		if (node == null)
			nodes.put(pos.immutable(), node = new Node());
		node.generator = generator;
		node.attach = attach;
		changed(node.links);
	}

	/** Removes the node and its wires, returning how many wires went with it. */
	public int removeNode(BlockPos pos) {
		Node node = nodes.remove(pos);
		if (node == null)
			return 0;
		for (BlockPos other : node.links) {
			Node otherNode = nodes.get(other);
			if (otherNode != null)
				otherNode.links.remove(pos);
		}
		changed(node.links);
		return node.links.size();
	}

	public enum LinkResult { OK, SAME, MISSING, TWO_GENERATORS, TOO_LONG, ALREADY_LINKED }

	public LinkResult link(BlockPos a, BlockPos b) {
		if (a.equals(b))
			return LinkResult.SAME;
		Node nodeA = nodes.get(a);
		Node nodeB = nodes.get(b);
		if (nodeA == null || nodeB == null)
			return LinkResult.MISSING;
		if (nodeA.generator && nodeB.generator)
			return LinkResult.TWO_GENERATORS;
		if (nodeA.attach.distanceTo(nodeB.attach) > MAX_LENGTH)
			return LinkResult.TOO_LONG;
		if (nodeA.links.contains(b))
			return LinkResult.ALREADY_LINKED;
		nodeA.links.add(b.immutable());
		nodeB.links.add(a.immutable());
		changed(Set.of(a, b));
		return LinkResult.OK;
	}

	public void setRunning(BlockPos pos, boolean running) {
		Node node = nodes.get(pos);
		if (node == null || node.running == running)
			return;
		node.running = running;
		changed(Set.of());
	}

	private void changed(Set<BlockPos> touched) {
		setDirty();
		wiresByChunk = null;
		Set<BlockPos> before = live;
		live = findLive();
		Set<BlockPos> toUpdate = new HashSet<>(touched);
		for (BlockPos pos : before)
			if (!live.contains(pos))
				toUpdate.add(pos);
		for (BlockPos pos : live)
			if (!before.contains(pos))
				toUpdate.add(pos);
		if (level == null)
			return;
		for (BlockPos pos : toUpdate)
			if (level.isLoaded(pos) && level.getBlockEntity(pos) != null)
				CatenaryNodeBehaviour.refresh(level, pos);
	}

	/** Every node a running generator reaches through the wires. */
	private Set<BlockPos> findLive() {
		Set<BlockPos> reached = new HashSet<>();
		Deque<BlockPos> queue = new ArrayDeque<>();
		nodes.forEach((pos, node) -> {
			if (node.generator && node.running && reached.add(pos))
				queue.add(pos);
		});
		while (!queue.isEmpty()) {
			Node node = nodes.get(queue.poll());
			if (node == null)
				continue;
			for (BlockPos next : node.links)
				if (nodes.containsKey(next) && reached.add(next))
					queue.add(next);
		}
		return reached;
	}

	// ---- queries

	public boolean isLive(BlockPos pos) {
		return live.contains(pos);
	}

	public boolean isGenerator(BlockPos pos) {
		Node node = nodes.get(pos);
		return node != null && node.generator;
	}

	public List<CatenaryNodeBehaviour.Connection> connectionsOf(BlockPos pos) {
		Node node = nodes.get(pos);
		if (node == null)
			return List.of();
		List<CatenaryNodeBehaviour.Connection> connections = new ArrayList<>();
		for (BlockPos other : node.links) {
			Node otherNode = nodes.get(other);
			if (otherNode != null)
				connections.add(new CatenaryNodeBehaviour.Connection(other, otherNode.attach, otherNode.generator));
		}
		return connections;
	}

	/** How far above the point the lowest live contact wire within reach is, NaN if there is none. */
	public double liveWireRise(Vec3 point, double reach, double maxRise) {
		List<Wire> wires = wiresNear(point);
		return wires.isEmpty() ? Double.NaN : Wire.lowestRise(wires, point, reach, maxRise);
	}

	private List<Wire> wiresNear(Vec3 point) {
		if (wiresByChunk == null)
			indexWires();
		return wiresByChunk.getOrDefault(ChunkPos.asLong(((int) Math.floor(point.x)) >> 4,
			((int) Math.floor(point.z)) >> 4), Collections.emptyList());
	}

	/** Live contact wires only: feeders do not reach the trains. */
	private void indexWires() {
		wiresByChunk = new HashMap<>();
		nodes.forEach((pos, node) -> {
			if (node.generator || !live.contains(pos))
				return;
			for (BlockPos other : node.links) {
				Node otherNode = nodes.get(other);
				if (otherNode == null || otherNode.generator || pos.compareTo(other) > 0)
					continue;
				Wire wire = new Wire(node.attach, otherNode.attach, false);
				int minX = ((int) Math.floor(Math.min(wire.from().x, wire.to().x) - 2)) >> 4;
				int maxX = ((int) Math.floor(Math.max(wire.from().x, wire.to().x) + 2)) >> 4;
				int minZ = ((int) Math.floor(Math.min(wire.from().z, wire.to().z) - 2)) >> 4;
				int maxZ = ((int) Math.floor(Math.max(wire.from().z, wire.to().z) + 2)) >> 4;
				for (int x = minX; x <= maxX; x++)
					for (int z = minZ; z <= maxZ; z++)
						wiresByChunk.computeIfAbsent(ChunkPos.asLong(x, z), k -> new ArrayList<>()).add(wire);
			}
		});
	}

	// ---- saving

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
		ListTag list = new ListTag();
		nodes.forEach((pos, node) -> {
			CompoundTag entry = new CompoundTag();
			entry.putLong("Pos", pos.asLong());
			entry.putBoolean("Generator", node.generator);
			entry.putBoolean("Running", node.running);
			entry.putDouble("X", node.attach.x);
			entry.putDouble("Y", node.attach.y);
			entry.putDouble("Z", node.attach.z);
			entry.putLongArray("Links", node.links.stream().mapToLong(BlockPos::asLong).toArray());
			list.add(entry);
		});
		tag.put("Nodes", list);
		return tag;
	}

	private static CatenaryNetwork load(CompoundTag tag, HolderLookup.Provider registries) {
		CatenaryNetwork network = new CatenaryNetwork();
		for (Tag element : tag.getList("Nodes", Tag.TAG_COMPOUND)) {
			CompoundTag entry = (CompoundTag) element;
			BlockPos pos = BlockPos.of(entry.getLong("Pos"));
			Node node = new Node();
			node.generator = entry.getBoolean("Generator");
			node.running = entry.getBoolean("Running");
			node.attach = new Vec3(entry.getDouble("X"), entry.getDouble("Y"), entry.getDouble("Z"));
			for (long link : entry.getLongArray("Links"))
				node.links.add(BlockPos.of(link));
			network.nodes.put(pos, node);
		}
		network.live = network.findLive();
		return network;
	}

}
