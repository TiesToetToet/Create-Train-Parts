package com.tiestoettoet.create_train_parts.compat.createaddition;

import org.jetbrains.annotations.Nullable;

import com.mrh0.createaddition.energy.IWireNode;
import com.mrh0.createaddition.energy.network.EnergyNetwork;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryConnectorBlockEntity;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryGeneratorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The parts that use Crafts & Additions' classes; only loaded when it is installed. */
final class CreateAdditionNodes {

	private CreateAdditionNodes() {}

	static CatenaryGeneratorBlockEntity generator(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		return new WiredGeneratorBlockEntity(type, pos, state);
	}

	static CatenaryConnectorBlockEntity connector(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		return new WiredConnectorBlockEntity(type, pos, state);
	}

	@Nullable
	private static IWireNode foreign(Level level, BlockPos pos) {
		BlockEntity be = level.getBlockEntity(pos);
		if (!(be instanceof IWireNode node) || be.isRemoved() || be instanceof CatenaryGeneratorBlockEntity
			|| be instanceof CatenaryConnectorBlockEntity)
			return null;
		return node;
	}

	static boolean isForeignNode(Level level, BlockPos pos) {
		return foreign(level, pos) != null;
	}

	@Nullable
	static Vec3 foreignAttach(Level level, BlockPos pos) {
		IWireNode node = foreign(level, pos);
		return node == null ? null : Vec3.atCenterOf(pos).add(node.getNodeOffset(0));
	}

	static int draw(Level level, BlockPos pos, int amount) {
		IWireNode node = foreign(level, pos);
		if (node == null || amount <= 0)
			return 0;
		EnergyNetwork network = node.getNetwork(0);
		if (network == null || !network.isValid())
			return 0;
		return network.pull(network.demand(amount));
	}

}
