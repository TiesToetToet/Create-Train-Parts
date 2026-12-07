package com.tiestoettoet.create_train_parts.content.trains.speedSign;

import java.util.EnumMap;
import java.util.Map;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A board that sets the speed limit for trains passing the bit of track it
 * was linked to. Placed like a train signal: click the track first. It
 * stands on its own post, or hangs from a sign pole behind or beside it.
 */
public class SpeedSignBlock extends HorizontalDirectionalBlock implements IBE<SpeedSignBlockEntity>, IWrenchable {

	public static final MapCodec<SpeedSignBlock> CODEC = simpleCodec(SpeedSignBlock::new);

	/** Where the sign is held from, seen from in front of the board. */
	public enum Mount implements StringRepresentable {
		POST, BACK, LEFT, RIGHT;

		@Override
		public String getSerializedName() {
			return name().toLowerCase();
		}

		/** The side a pole has to be on, for a sign facing this way. */
		Direction poleSide(Direction facing) {
			return switch (this) {
				case BACK -> facing.getOpposite();
				case LEFT -> facing.getClockWise();
				case RIGHT -> facing.getCounterClockWise();
				case POST -> null;
			};
		}
	}

	public static final EnumProperty<Mount> MOUNT = EnumProperty.create("mount", Mount.class);

	/** All modelled facing north, board front facing north. */
	private static final Map<Mount, VoxelShaper> SHAPES = new EnumMap<>(Mount.class);
	static {
		VoxelShape board = Block.box(3, 4, 8, 13, 16, 9);
		SHAPES.put(Mount.POST, VoxelShaper.forHorizontal(Shapes.or(board,
			Block.box(7, 0, 9, 9, 14, 11), Block.box(6, 0, 8, 10, 1, 12)), Direction.NORTH));
		SHAPES.put(Mount.BACK, VoxelShaper.forHorizontal(Block.box(3, 4, 15, 13, 16, 16), Direction.NORTH));
		SHAPES.put(Mount.LEFT, VoxelShaper.forHorizontal(Shapes.or(board,
			Block.box(13, 6, 8, 16, 7, 9), Block.box(13, 13, 8, 16, 14, 9)), Direction.NORTH));
		SHAPES.put(Mount.RIGHT, VoxelShaper.forHorizontal(Shapes.or(board,
			Block.box(0, 6, 8, 3, 7, 9), Block.box(0, 13, 8, 3, 14, 9)), Direction.NORTH));
	}

	public SpeedSignBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(MOUNT, Mount.POST));
	}

	@Override
	protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING, MOUNT));
	}

	/** How far into the block the front of the board is, in pixels from the north side when facing north. */
	public static float boardFront(BlockState state) {
		return state.getValue(MOUNT) == Mount.BACK ? 15 : 8;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
		Direction clickedAgainst = context.getClickedFace().getOpposite();
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		for (Mount mount : Mount.values())
			if (mount != Mount.POST && mount.poleSide(state.getValue(FACING)) == clickedAgainst
				&& isPole(level, pos, clickedAgainst))
				return state.setValue(MOUNT, mount);
		return withMount(state, level, pos);
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState,
		LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
		return withMount(state, level, pos);
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		InteractionResult result = IWrenchable.super.onWrenched(state, context);
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState rotated = level.getBlockState(pos);
		if (rotated.getBlock() == this) {
			BlockState mounted = withMount(rotated, level, pos);
			if (mounted != rotated)
				level.setBlock(pos, mounted, Block.UPDATE_ALL);
		}
		return result;
	}

	/** Keeps the current pole if it is still there, otherwise finds another or stands on the post. */
	private static BlockState withMount(BlockState state, LevelAccessor level, BlockPos pos) {
		Direction facing = state.getValue(FACING);
		Mount current = state.getValue(MOUNT);
		if (current != Mount.POST && isPole(level, pos, current.poleSide(facing)))
			return state;
		for (Mount mount : new Mount[] { Mount.BACK, Mount.LEFT, Mount.RIGHT })
			if (isPole(level, pos, mount.poleSide(facing)))
				return state.setValue(MOUNT, mount);
		return state.setValue(MOUNT, Mount.POST);
	}

	private static boolean isPole(BlockGetter level, BlockPos pos, Direction side) {
		return level.getBlockState(pos.relative(side)).getBlock() instanceof SignPoleBlock;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(MOUNT)).get(state.getValue(FACING));
	}

	@Override
	public Class<SpeedSignBlockEntity> getBlockEntityClass() {
		return SpeedSignBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends SpeedSignBlockEntity> getBlockEntityType() {
		return SpeedSignFeature.SPEED_SIGN_ENTITY.get();
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		IBE.onRemove(state, level, pos, newState);
	}

}
