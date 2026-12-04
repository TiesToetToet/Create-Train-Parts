package com.tiestoettoet.create_train_parts.content.trains.bogey;

import com.simibubi.create.content.trains.bogey.BogeySizes;
import com.simibubi.create.content.trains.bogey.StandardBogeyBlock;
import com.simibubi.create.content.trains.bogey.StandardBogeyBlockEntity;
import com.tiestoettoet.create_train_parts.AllBlockEntityTypes;

import net.minecraft.world.level.block.entity.BlockEntityType;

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
	public BlockEntityType<? extends StandardBogeyBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.JACOBS_BOGEY.get();
	}
}
