package com.tiestoettoet.create_train_parts.content.trains.catenary;

import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.tiestoettoet.create_train_parts.infrastructure.config.CTPServerConfig;
import com.tiestoettoet.create_train_parts.compat.createaddition.CreateAdditionCompat;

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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
		/** Powering the wire: a generator turning or fed with energy, or a connector fed with energy. */
		boolean running;
		/** The voltage it powers the wire with, as a share of full voltage. */
		float voltage;
		/**
		 * Another mod's wire node, like a Crafts & Additions connector, feeding the
		 * wire from its energy network. It counts as a generator; the network ticks it.
		 */
		boolean foreign;
		/** Foreign nodes only: game time it last got all the energy it asked for. */
		long lastFed = Long.MIN_VALUE / 2;
		final Set<BlockPos> links = new HashSet<>();
		/** The links made with Power Cable: plain cables that carry power but are no contact wire. */
		final Set<BlockPos> cables = new HashSet<>();

		boolean isCable(BlockPos other) {
			return cables.contains(other);
		}
	}

	private final Map<BlockPos, Node> nodes = new HashMap<>();
	private Set<BlockPos> live = Set.of();
	/** Each live node's power grid: the nodes it shares wires with, and their running generators. */
	private Map<BlockPos, Grid> grids = Map.of();
	/** Live contact wires (arm to arm) by the chunks they pass over. */
	private Map<Long, List<GridWire>> wiresByChunk;
	private ServerLevel level;
	/** Game time of the next check for nodes whose block has gone. */
	private long nextSweep;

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

	/**
	 * Adds another mod's wire node, a Crafts & Additions connector, as a feeder,
	 * or updates where our wire attaches to it. False if one of ours is there.
	 */
	public boolean putForeignNode(BlockPos pos, Vec3 attach) {
		Node node = nodes.get(pos);
		if (node != null && !node.foreign)
			return false;
		if (node != null && node.attach.equals(attach))
			return true;
		if (node == null)
			nodes.put(pos.immutable(), node = new Node());
		node.generator = true;
		node.foreign = true;
		node.attach = attach;
		changed(node.links);
		return true;
	}

	/** How long a feeder stays on after its energy ran short, so trains don't flicker on and off, in ticks. */
	private static final int FEEDER_GRACE = 20;

	/**
	 * Runs foreign feeders once a server tick: each takes the energy its share
	 * of the trains' load needs from its mod's network, or a trickle with no
	 * trains, and powers the wire while it gets it. Feeders whose block is gone,
	 * or with no wires left, are removed, dropping their wires.
	 */
	public void tickForeign() {
		if (level == null)
			return;
		long time = level.getGameTime();
		List<BlockPos> gone = null;
		Map<BlockPos, Boolean> states = null;
		for (Map.Entry<BlockPos, Node> entry : nodes.entrySet()) {
			Node node = entry.getValue();
			if (!node.foreign)
				continue;
			BlockPos pos = entry.getKey();
			if (!level.isLoaded(pos))
				continue;
			if (node.links.isEmpty() || !CreateAdditionCompat.isForeignNode(level, pos)) {
				if (gone == null)
					gone = new ArrayList<>();
				gone.add(pos);
				continue;
			}
			int needed = Math.max(1, (int) Math.ceil(loadShare(pos, time) * CTPServerConfig.ENERGY_PER_STRESS_UNIT.get()));
			if (CreateAdditionCompat.drawFromForeign(level, pos, needed) >= needed)
				node.lastFed = time;
			if (states == null)
				states = new HashMap<>();
			states.put(pos, time - node.lastFed <= FEEDER_GRACE);
		}
		if (states != null)
			states.forEach((pos, running) -> setSource(pos, running, running ? 1 : 0));
		if (gone != null)
			for (BlockPos pos : gone)
				removeNode(pos).drop(level, pos);
	}

	/** The wires taken down with a node: how many of each kind, to give back. */
	public record Removed(int catenary, int cables) {

		static final Removed NONE = new Removed(0, 0);

		public void drop(ServerLevel level, BlockPos pos) {
			if (catenary > 0)
				Block.popResource(level, pos, new ItemStack(CatenaryFeature.CATENARY_WIRE.get(), catenary));
			if (cables > 0)
				Block.popResource(level, pos, new ItemStack(CatenaryFeature.POWER_CABLE.get(), cables));
		}

		/** Puts the wires in the player's inventory, dropping what doesn't fit at their feet. */
		public void give(Player player) {
			if (catenary > 0)
				player.getInventory().placeItemBackInInventory(new ItemStack(CatenaryFeature.CATENARY_WIRE.get(), catenary));
			if (cables > 0)
				player.getInventory().placeItemBackInInventory(new ItemStack(CatenaryFeature.POWER_CABLE.get(), cables));
		}

	}

	/** Removes the node and its wires, returning how many of each kind went with it. */
	public Removed removeNode(BlockPos pos) {
		Node node = nodes.remove(pos);
		if (node == null)
			return Removed.NONE;
		for (BlockPos other : node.links) {
			Node otherNode = nodes.get(other);
			if (otherNode != null) {
				otherNode.links.remove(pos);
				otherNode.cables.remove(pos);
			}
		}
		changed(node.links);
		return new Removed(node.links.size() - node.cables.size(), node.cables.size());
	}

	/** Takes down the wire between two nodes, returning what it was: nothing if they weren't wired together. */
	public Removed unlink(BlockPos a, BlockPos b) {
		Node nodeA = nodes.get(a);
		Node nodeB = nodes.get(b);
		if (nodeA == null || nodeB == null || !nodeA.links.remove(b))
			return Removed.NONE;
		nodeB.links.remove(a);
		boolean cable = nodeA.cables.remove(b);
		nodeB.cables.remove(a);
		changed(Set.of(a, b));
		return cable ? new Removed(0, 1) : new Removed(1, 0);
	}

	public enum LinkResult { OK, SAME, MISSING, TWO_GENERATORS, NEEDS_CABLE, TOO_LONG, ALREADY_LINKED }

	/**
	 * Links two nodes. Catenary is a contact wire, hung between two
	 * connectors only; a Power Cable links anything, but trains can't
	 * draw power from it.
	 */
	public LinkResult link(BlockPos a, BlockPos b, boolean cable) {
		if (a.equals(b))
			return LinkResult.SAME;
		Node nodeA = nodes.get(a);
		Node nodeB = nodes.get(b);
		if (nodeA == null || nodeB == null)
			return LinkResult.MISSING;
		if (nodeA.generator && nodeB.generator)
			return LinkResult.TWO_GENERATORS;
		if (!cable && (nodeA.generator || nodeB.generator))
			return LinkResult.NEEDS_CABLE;
		if (nodeA.attach.distanceTo(nodeB.attach) > MAX_LENGTH)
			return LinkResult.TOO_LONG;
		if (nodeA.links.contains(b))
			return LinkResult.ALREADY_LINKED;
		nodeA.links.add(b.immutable());
		nodeB.links.add(a.immutable());
		if (cable) {
			nodeA.cables.add(b.immutable());
			nodeB.cables.add(a.immutable());
		}
		changed(Set.of(a, b));
		return LinkResult.OK;
	}

	/** Whether a node powers the wire, and with what voltage, as a share of full voltage. */
	public void setSource(BlockPos pos, boolean running, float voltage) {
		Node node = nodes.get(pos);
		if (node == null)
			return;
		boolean speedChanged = Math.abs(node.voltage - voltage) >= .002f;
		node.voltage = voltage;
		if (node.running != running) {
			node.running = running;
			changed(Set.of());
		} else if (speedChanged) {
			setDirty();
			grids = findGrids();
			wiresByChunk = null;
		}
	}

	private void changed(Set<BlockPos> touched) {
		setDirty();
		wiresByChunk = null;
		Set<BlockPos> before = live;
		live = findLive();
		grids = findGrids();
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

	/** Every node a running source reaches through the wires. */
	private Set<BlockPos> findLive() {
		Set<BlockPos> reached = new HashSet<>();
		Deque<BlockPos> queue = new ArrayDeque<>();
		nodes.forEach((pos, node) -> {
			if (node.running && reached.add(pos))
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

	/**
	 * A set of nodes joined by wires and powered by one or more running
	 * sources. Its voltage is the highest of theirs, and the trains on its
	 * wires load all of them evenly.
	 */
	static class Grid {
		float voltage;
		int sources;
		/** Load put on the grid by trains, in stress units: this tick's so far, and last tick's. */
		long loadTick = Long.MIN_VALUE;
		double load, lastLoad;
	}

	private Map<BlockPos, Grid> findGrids() {
		Map<BlockPos, Grid> found = new HashMap<>();
		for (BlockPos start : live) {
			if (found.containsKey(start))
				continue;
			Grid grid = new Grid();
			Deque<BlockPos> queue = new ArrayDeque<>();
			queue.add(start);
			found.put(start, grid);
			while (!queue.isEmpty()) {
				BlockPos pos = queue.poll();
				Node node = nodes.get(pos);
				if (node == null)
					continue;
				if (node.running) {
					grid.sources++;
					grid.voltage = Math.max(grid.voltage, node.voltage);
				}
				for (BlockPos next : node.links)
					if (live.contains(next) && !found.containsKey(next)) {
						found.put(next, grid);
						queue.add(next);
					}
			}
		}
		return found;
	}

	// ---- trains drawing power

	/** A live contact wire above a pantograph: how far up it is and the grid it belongs to. */
	public record Contact(double rise, Grid grid) {

		/** The wire's voltage, as a share of full voltage. */
		public float voltage() {
			return grid.voltage;
		}

	}

	/** The lowest live contact wire within reach above the point, or null if there is none. */
	public Contact findContact(Vec3 point, double reach, double maxRise) {
		sweepStaleNodes();
		Contact best = null;
		for (GridWire gridWire : wiresNear(point)) {
			double rise = gridWire.wire.riseAbove(point, reach, maxRise);
			if (!Double.isNaN(rise) && (best == null || rise < best.rise()))
				best = new Contact(rise, gridWire.grid);
		}
		return best;
	}

	/** Something touching this live wire draws this much, in stress units, this tick. */
	public void addLoad(Contact contact, double stress, long gameTime) {
		addLoad(contact.grid(), stress, gameTime);
	}

	/** A train on the grid's wires draws this much, in stress units, this tick. */
	public void addLoad(Grid grid, double stress, long gameTime) {
		rollLoad(grid, gameTime);
		grid.load += stress;
	}

	/**
	 * Something at a live node draws this much, in stress units, this tick.
	 * Returns false, drawing nothing, if the node isn't live.
	 */
	public boolean addLoad(BlockPos pos, double stress, long gameTime) {
		Grid grid = grids.get(pos);
		if (grid == null || grid.sources == 0)
			return false;
		addLoad(grid, stress, gameTime);
		return true;
	}

	/** Whether a source other than this node powers its grid. */
	public boolean poweredByOthers(BlockPos pos) {
		Grid grid = grids.get(pos);
		Node node = nodes.get(pos);
		return grid != null && grid.sources > (node != null && node.running ? 1 : 0);
	}

	/** The share of the trains' load this source carries, from the last full tick. */
	public double loadShare(BlockPos source, long gameTime) {
		Node node = nodes.get(source);
		Grid grid = grids.get(source);
		if (node == null || !node.running || grid == null || grid.sources == 0)
			return 0;
		rollLoad(grid, gameTime);
		return grid.lastLoad / grid.sources;
	}

	private static void rollLoad(Grid grid, long gameTime) {
		if (grid.loadTick == gameTime)
			return;
		grid.lastLoad = grid.loadTick == gameTime - 1 ? grid.load : 0;
		grid.load = 0;
		grid.loadTick = gameTime;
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
				connections.add(new CatenaryNodeBehaviour.Connection(other, otherNode.attach, otherNode.generator,
					node.isCable(other)));
		}
		return connections;
	}

	/** How far above the point the lowest live contact wire within reach is, NaN if there is none. */
	public double liveWireRise(Vec3 point, double reach, double maxRise) {
		Contact contact = findContact(point, reach, maxRise);
		return contact == null ? Double.NaN : contact.rise();
	}

	/**
	 * Drops nodes whose connector or generator is no longer there. Breaking
	 * one removes it from the network, but a block can also vanish without
	 * being broken, like one whose mod or name is gone when a world loads,
	 * and its wires would stay live and invisible. Only nodes in loaded
	 * chunks are checked, at most once a second.
	 */
	private void sweepStaleNodes() {
		if (level == null || level.getGameTime() < nextSweep)
			return;
		nextSweep = level.getGameTime() + 20;
		List<BlockPos> stale = new ArrayList<>();
		nodes.forEach((pos, node) -> {
			// foreign feeders are checked by tickForeign
			if (!node.foreign && level.isLoaded(pos) && BlockEntityBehaviour.get(level, pos, CatenaryNodeBehaviour.TYPE) == null)
				stale.add(pos);
		});
		for (BlockPos pos : stale)
			removeNode(pos);
	}

	private record GridWire(Wire wire, Grid grid) {}

	private List<GridWire> wiresNear(Vec3 point) {
		if (wiresByChunk == null)
			indexWires();
		return wiresByChunk.getOrDefault(ChunkPos.asLong(((int) Math.floor(point.x)) >> 4,
			((int) Math.floor(point.z)) >> 4), Collections.emptyList());
	}

	/** Live contact wires only: feeders and power cables do not reach the trains. */
	private void indexWires() {
		wiresByChunk = new HashMap<>();
		nodes.forEach((pos, node) -> {
			if (node.generator || !live.contains(pos))
				return;
			for (BlockPos other : node.links) {
				Node otherNode = nodes.get(other);
				if (otherNode == null || otherNode.generator || node.isCable(other) || pos.compareTo(other) > 0)
					continue;
				Wire wire = new Wire(node.attach, otherNode.attach, false);
				GridWire gridWire = new GridWire(wire, grids.get(pos));
				int minX = ((int) Math.floor(Math.min(wire.from().x, wire.to().x) - 2)) >> 4;
				int maxX = ((int) Math.floor(Math.max(wire.from().x, wire.to().x) + 2)) >> 4;
				int minZ = ((int) Math.floor(Math.min(wire.from().z, wire.to().z) - 2)) >> 4;
				int maxZ = ((int) Math.floor(Math.max(wire.from().z, wire.to().z) + 2)) >> 4;
				for (int x = minX; x <= maxX; x++)
					for (int z = minZ; z <= maxZ; z++)
						wiresByChunk.computeIfAbsent(ChunkPos.asLong(x, z), k -> new ArrayList<>()).add(gridWire);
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
			entry.putFloat("Voltage", node.voltage);
			if (node.foreign)
				entry.putBoolean("Foreign", true);
			entry.putDouble("X", node.attach.x);
			entry.putDouble("Y", node.attach.y);
			entry.putDouble("Z", node.attach.z);
			entry.putLongArray("Links", node.links.stream().mapToLong(BlockPos::asLong).toArray());
			if (!node.cables.isEmpty())
				entry.putLongArray("Cables", node.cables.stream().mapToLong(BlockPos::asLong).toArray());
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
			node.voltage = entry.contains("Voltage") ? entry.getFloat("Voltage") : 1;
			node.foreign = entry.getBoolean("Foreign");
			node.attach = new Vec3(entry.getDouble("X"), entry.getDouble("Y"), entry.getDouble("Z"));
			for (long link : entry.getLongArray("Links"))
				node.links.add(BlockPos.of(link));
			for (long cable : entry.getLongArray("Cables"))
				node.cables.add(BlockPos.of(cable));
			network.nodes.put(pos, node);
		}
		network.live = network.findLive();
		network.grids = network.findGrids();
		return network;
	}

}
