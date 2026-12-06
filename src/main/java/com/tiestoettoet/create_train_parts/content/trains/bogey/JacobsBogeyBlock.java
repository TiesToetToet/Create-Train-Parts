package com.tiestoettoet.create_train_parts.content.trains.bogey;

import com.simibubi.create.content.trains.bogey.BogeySizes;
import com.simibubi.create.content.trains.bogey.StandardBogeyBlock;
import com.simibubi.create.content.trains.bogey.StandardBogeyBlockEntity;
import com.tiestoettoet.create_train_parts.AllBlockEntityTypes;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.Vec3;

/**
 * A small bogey that can join the neighbouring carriage's into one Jacobs
 * bogie, see {@link JacobsBogey}. It is one of the standard style's sizes.
 */
public class JacobsBogeyBlock extends StandardBogeyBlock {

	public JacobsBogeyBlock(Properties props, BogeySizes.BogeySize size) {
		super(props, size);
	}

	@Override
	public double getWheelRadius() {
		// Rolls like a small bogey; the size's own radius only orders the cycle
		return 6.5 / 16d;
	}

	@Override
	public double getWheelPointSpacing() {
		// A single axle, so its two track points stay within its own block and
		// don't overlap a neighbour's when carriages are a block apart
		return 1;
	}

	@Override
	public Vec3 getConnectorAnchorOffset() {
		// The coupling ends at the single axle's couplers, a quarter block closer
		// in than on Create's two axle bogey, the same as Steam 'n' Rails' single
		// axle bogey
		return new Vec3(0, 7 / 32f, .75f);
	}

	@Override
	public BlockEntityType<? extends StandardBogeyBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.JACOBS_BOGEY.get();
	}
}
