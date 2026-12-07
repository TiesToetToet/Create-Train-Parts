package com.tiestoettoet.create_train_parts.content.trains.speedSign;

import com.simibubi.create.content.trains.graph.DimensionPalette;
import com.simibubi.create.content.trains.graph.TrackNode;
import com.simibubi.create.content.trains.signal.SingleBlockEntityEdgePoint;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The spot on the track a speed sign points at. Like a signal it only applies
 * to trains going one way: those heading for the second node of the edge it
 * was placed on.
 */
public class SpeedSignPoint extends SingleBlockEntityEdgePoint {

	/** Kilo-blocks per hour, 0 lifts the limit. */
	private int limit;

	public int getLimit() {
		return limit;
	}

	public void setLimit(int limit) {
		this.limit = limit;
	}

	/** Whether a train heading for this node should obey the sign. */
	public boolean appliesTowards(TrackNode next) {
		return isPrimary(next);
	}

	@Override
	public void blockEntityAdded(BlockEntity blockEntity, boolean front) {
		super.blockEntityAdded(blockEntity, front);
		if (blockEntity instanceof SpeedSignBlockEntity sign)
			limit = sign.getLimit();
	}

	@Override
	public void read(CompoundTag nbt, HolderLookup.Provider registries, boolean migration, DimensionPalette dimensions) {
		super.read(nbt, registries, migration, dimensions);
		if (!migration)
			limit = nbt.getInt("Limit");
	}

	@Override
	public void write(CompoundTag nbt, HolderLookup.Provider registries, DimensionPalette dimensions) {
		super.write(nbt, registries, dimensions);
		nbt.putInt("Limit", limit);
	}

	@Override
	public void read(FriendlyByteBuf buffer, DimensionPalette dimensions) {
		super.read(buffer, dimensions);
		limit = buffer.readVarInt();
	}

	@Override
	public void write(FriendlyByteBuf buffer, DimensionPalette dimensions) {
		super.write(buffer, dimensions);
		buffer.writeVarInt(limit);
	}

}
