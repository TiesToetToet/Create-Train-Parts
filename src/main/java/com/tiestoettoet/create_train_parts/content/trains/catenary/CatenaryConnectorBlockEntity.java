package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.util.List;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class CatenaryConnectorBlockEntity extends SmartBlockEntity {

	public CatenaryNodeBehaviour node;

	public CatenaryConnectorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		behaviours.add(node = new CatenaryNodeBehaviour(this, false,
			() -> CatenaryConnectorBlock.attachPoint(worldPosition)));
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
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
