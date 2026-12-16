package com.tiestoettoet.create_train_parts.content.trains.accumulator;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.mojang.serialization.MapCodec;

/**
 * A battery for trains. Placed, it stores energy (FE) like any accumulator;
 * on a train, the train's accumulators pool their energy to drive it away
 * from the wire, charge under it, and take some back when braking.
 * Stacked, accumulators join into one tall battery that shares its energy.
 */
public class TrainAccumulatorBlock extends HorizontalDirectionalBlock implements IBE<TrainAccumulatorBlockEntity>, IWrenchable {

	public static final MapCodec<TrainAccumulatorBlock> CODEC = simpleCodec(TrainAccumulatorBlock::new);
	/** Joined to an accumulator above or below. */
	public static final BooleanProperty UP = BlockStateProperties.UP;
	public static final BooleanProperty DOWN = BlockStateProperties.DOWN;


	public TrainAccumulatorBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING, UP, DOWN));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
			.setValue(UP, level.getBlockState(pos.above()).getBlock() instanceof TrainAccumulatorBlock)
			.setValue(DOWN, level.getBlockState(pos.below()).getBlock() instanceof TrainAccumulatorBlock);
	}

	/** Joins to accumulators above and below, only along the vertical. */
	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState,
		LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
		if (direction == Direction.UP)
			return state.setValue(UP, neighbourState.getBlock() instanceof TrainAccumulatorBlock);
		if (direction == Direction.DOWN)
			return state.setValue(DOWN, neighbourState.getBlock() instanceof TrainAccumulatorBlock);
		return state;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.block();
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	/** A comparator reads how full it is. */
	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return getBlockEntityOptional(level, pos).map(be -> {
			int max = be.stackEnergy.getMaxEnergyStored();
			return max <= 0 ? 0 : (int) Math.ceil(15d * be.stackEnergy.getEnergyStored() / max);
		}).orElse(0);
	}

	@Override
	public Class<TrainAccumulatorBlockEntity> getBlockEntityClass() {
		return TrainAccumulatorBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends TrainAccumulatorBlockEntity> getBlockEntityType() {
		return AccumulatorFeature.ACCUMULATOR_ENTITY.get();
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		IBE.onRemove(state, level, pos, newState);
	}

}
