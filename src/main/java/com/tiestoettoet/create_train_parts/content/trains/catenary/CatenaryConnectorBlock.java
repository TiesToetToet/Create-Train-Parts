package com.tiestoettoet.create_train_parts.content.trains.catenary;

import com.simibubi.create.content.decoration.girder.GirderBlock;
import com.simibubi.create.foundation.block.IBE;

import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Hooks around the underside of a metal girder and holds the contact wire.
 * Needs a plain horizontal girder right above it: running along X or Z, with
 * nothing joined on top or below. Link connectors with catenary wire.
 */
public class CatenaryConnectorBlock extends Block implements IBE<CatenaryConnectorBlockEntity> {

	/** The way the girder above runs. */
	public static final EnumProperty<Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

	/** Where the wire hangs: the bottom of the insulator. */
	public static final double WIRE_HEIGHT = 11 / 16d;

	/** The hook, insulator and clamp, modelled for a girder along X. */
	private static final VoxelShaper SHAPE = VoxelShaper.forHorizontalAxis(Shapes.or(
		Block.box(5, 20, 3, 11, 21, 6),
		Block.box(5, 20, 10, 11, 21, 13),
		Block.box(5, 14, 12, 11, 15, 13),
		Block.box(7.5, 14.025, 3, 8.5, 14.975, 13),
		Block.box(5, 14, 3, 11, 15, 4),
		Block.box(5, 15, 12, 6, 20, 13),
		Block.box(10, 15, 12, 11, 20, 13),
		Block.box(10, 15, 3, 11, 20, 4),
		Block.box(5, 15, 3, 6, 20, 4),
		Block.box(6, 11.9, 6, 10, 12.9, 10),
		Block.box(6, 13.9, 6, 10, 15.9, 10),
		Block.box(7, 10.9, 7, 9, 14.9, 9)), Axis.X);

	public CatenaryConnectorBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(AXIS, Axis.X));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(AXIS));
	}

	/** The axis of a girder the connector can hang from, or null if it cannot. */
	public static Axis girderAxis(BlockState above) {
		if (!(above.getBlock() instanceof GirderBlock))
			return null;
		if (above.getValue(GirderBlock.TOP) || above.getValue(GirderBlock.BOTTOM))
			return null;
		boolean x = above.getValue(GirderBlock.X);
		boolean z = above.getValue(GirderBlock.Z);
		if (x == z)
			return null;
		return x ? Axis.X : Axis.Z;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Axis axis = girderAxis(context.getLevel().getBlockState(context.getClickedPos().above()));
		return axis == null ? null : defaultBlockState().setValue(AXIS, axis);
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return girderAxis(level.getBlockState(pos.above())) != null;
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState,
		LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
		if (direction != Direction.UP)
			return state;
		Axis axis = girderAxis(neighbourState);
		return axis == null ? Blocks.AIR.defaultBlockState() : state.setValue(AXIS, axis);
	}

	public static Vec3 attachPoint(BlockPos pos) {
		return Vec3.atBottomCenterOf(pos).add(0, WIRE_HEIGHT, 0);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE.get(state.getValue(AXIS));
	}

	@Override
	public Class<CatenaryConnectorBlockEntity> getBlockEntityClass() {
		return CatenaryConnectorBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CatenaryConnectorBlockEntity> getBlockEntityType() {
		return CatenaryFeature.CONNECTOR_ENTITY.get();
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		IBE.onRemove(state, level, pos, newState);
	}

}
