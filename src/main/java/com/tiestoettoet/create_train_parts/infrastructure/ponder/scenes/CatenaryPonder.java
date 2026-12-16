package com.tiestoettoet.create_train_parts.infrastructure.ponder.scenes;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.tiestoettoet.create_train_parts.content.trains.accumulator.TrainAccumulatorBlockEntity;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryConnectorBlock;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryConnectorBlockEntity;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryFeature;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryGeneratorBlock;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryNodeBehaviour.Connection;
import com.tiestoettoet.create_train_parts.infrastructure.config.CTPServerConfig;

import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Helpers for the catenary and accumulator ponder scenes, which have no wire network or energy to run. */
final class CatenaryPonder {

	private CatenaryPonder() {}

	/**
	 * The wires of a scene. Ponder worlds have no wire network, so the
	 * connectors are told what to draw: every wire at a connector, each time.
	 */
	static final class Wiring {
		private final Map<BlockPos, List<Connection>> wires = new LinkedHashMap<>();
		private final Map<BlockPos, Vec3> attach = new LinkedHashMap<>();
		private final Set<BlockPos> generators = new HashSet<>();

		/** A connector hanging under a beam along {@code beam}, as the schematics have them. */
		Wiring hanging(BlockPos pos, Axis beam) {
			return connector(pos, Direction.DOWN, beam);
		}

		Wiring connector(BlockPos pos, Direction facing, Axis axis) {
			BlockState state = CatenaryFeature.CATENARY_CONNECTOR.getDefaultState()
				.setValue(CatenaryConnectorBlock.FACING, facing)
				.setValue(CatenaryConnectorBlock.AXIS, axis);
			attach.put(pos, CatenaryConnectorBlock.attachPoint(pos, state));
			wires.putIfAbsent(pos, new ArrayList<>());
			return this;
		}

		Wiring generator(BlockPos pos) {
			attach.put(pos, CatenaryGeneratorBlock.attachPoint(pos));
			generators.add(pos);
			return this;
		}

		Wiring link(BlockPos a, BlockPos b) {
			add(a, b);
			add(b, a);
			return this;
		}

		private void add(BlockPos from, BlockPos to) {
			if (!generators.contains(from))
				wires.get(from).add(new Connection(to, attach.get(to), generators.contains(to), false));
		}

		/** Shows the wires so far, live (powered) or not. */
		void show(CreateSceneBuilder scene, boolean live) {
			wires.forEach((pos, list) -> {
				List<Connection> copy = List.copyOf(list);
				scene.world().modifyBlockEntity(pos, CatenaryConnectorBlockEntity.class,
					be -> be.node.showInPonder(copy, live));
			});
		}
	}

	/** Ponder's default camera: looking 35 degrees down, turned 145 degrees. */
	static final float DEFAULT_PITCH = -35, DEFAULT_YAW = 145;
	/** Lower than the default, to see the trains and wires more from the side. */
	static final float SIDE_PITCH = -26, SIDE_YAW = 160;

	/** Starts the scene with the camera lower and more from the side than Ponder's default. */
	static void sideView(CreateSceneBuilder scene) {
		scene.addInstruction(ponder -> {
			ponder.getTransform().xRotation.startWithValue(SIDE_PITCH);
			ponder.getTransform().yRotation.startWithValue(SIDE_YAW);
		});
	}

	static int capacity() {
		return CTPServerConfig.orDefault(CTPServerConfig.ACCUMULATOR_CAPACITY);
	}

	/**
	 * Charges stacks of accumulators to this share of full, each filled from
	 * the bottom up, as they settle in the world.
	 */
	static void charge(CreateSceneBuilder scene, SceneBuildingUtil util, List<List<BlockPos>> stacks, double share) {
		int capacity = capacity();
		for (List<BlockPos> stack : stacks) {
			long left = Math.round(share * capacity * stack.size());
			for (BlockPos pos : stack) {
				int energy = (int) Math.min(capacity, left);
				left -= energy;
				scene.world().modifyBlockEntityNBT(util.select().position(pos), TrainAccumulatorBlockEntity.class,
					nbt -> nbt.putInt("Energy", energy));
			}
		}
	}

	/** Charges or drains stacks from one share to another, a step every two ticks. */
	static void chargeOver(CreateSceneBuilder scene, SceneBuildingUtil util, List<List<BlockPos>> stacks,
		double from, double to, int ticks) {
		int steps = Math.max(1, ticks / 2);
		for (int i = 1; i <= steps; i++) {
			charge(scene, util, stacks, from + (to - from) * i / steps);
			scene.idle(2);
		}
	}

}
