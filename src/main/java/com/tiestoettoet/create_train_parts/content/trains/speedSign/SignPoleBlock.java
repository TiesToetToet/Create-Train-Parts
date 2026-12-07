package com.tiestoettoet.create_train_parts.content.trains.speedSign;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A thin upright pole that speed signs can hang from. */
public class SignPoleBlock extends Block implements IWrenchable {

	private static final VoxelShape SHAPE = Block.box(6, 0, 6, 10, 16, 10);

	public SignPoleBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

}
