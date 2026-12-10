package com.tiestoettoet.create_train_parts.content.trains.catenary;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.createmod.catnip.math.VoxelShaper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Goes on a carriage roof. On a moving train it reaches up to a live wire
 * overhead, and while it touches one the train runs as an electric train.
 */
public class PantographBlock extends HorizontalDirectionalBlock implements IBE<PantographBlockEntity>, IWrenchable {

	public static final MapCodec<PantographBlock> CODEC = simpleCodec(PantographBlock::new);

	/** The base plate, the hinge frame and the two side rails, modelled facing north. */
	private static final VoxelShaper SHAPE = VoxelShaper.forHorizontal(Shapes.or(
		Block.box(1, 0, 1, 15, 1, 15),
		Block.box(4, 1, 12, 12, 3, 14),
		Block.box(4, 1, 2, 7, 3, 12),
		Block.box(9, 1, 2, 12, 3, 12)), Direction.NORTH);

	private final boolean wooden;

	public PantographBlock(Properties properties) {
		this(properties, false);
	}

	public PantographBlock(Properties properties, boolean wooden) {
		super(properties);
		this.wooden = wooden;
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	/** Whether this is the wooden version, which only looks different. */
	public boolean isWooden() {
		return wooden;
	}

	@Override
	protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE.get(state.getValue(FACING));
	}

	@Override
	public Class<PantographBlockEntity> getBlockEntityClass() {
		return PantographBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends PantographBlockEntity> getBlockEntityType() {
		return CatenaryFeature.PANTOGRAPH_ENTITY.get();
	}

}
