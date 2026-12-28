package com.tiestoettoet.create_train_parts.content.decoration.slidingHatch;

import com.tiestoettoet.create_train_parts.content.decoration.TrainPartRow;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import javax.annotation.Nullable;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.block.IHaveBigOutline;
import com.tiestoettoet.create_train_parts.AllBlockEntityTypes;
import com.tiestoettoet.create_train_parts.foundation.block.copycat.CopycatMaterialBehaviour;

import net.createmod.catnip.data.Iterate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A sliding window for roofs and ceilings. It lies in the top or bottom of its
 * block and opens by lifting out of it, away from the middle of the block, and
 * sliding a whole block across. Hatches next to each other with the same half,
 * direction and material open together.
 * <p>
 * The direction it slides is kept in {@link #SLIDE} rather than a facing
 * property: the model never turns with it, so the panel's textures, connected
 * textures and copied materials all stay lined up with the world.
 */
public class SlidingHatchBlock extends Block implements IBE<SlidingHatchBlockEntity>, IHaveBigOutline, IWrenchable {


	public static final DirectionProperty SLIDE = DirectionProperty.create("slide", Direction.Plane.HORIZONTAL);
	public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
	public static final BooleanProperty VISIBLE = BooleanProperty.create("visible");

	/** How thick the panel is, in pixels. */
	public static final float THICKNESS = 3;
	/** How far an open panel has moved out of its block, in pixels. */
	public static final float LIFT = 2.9f;
	/** How far an open panel has slid across, in pixels. */
	public static final float TRAVEL = 15;

	/** Groups bigger than this are not followed any further. */
	private static final int MAX_GROUP = 256;

	private static final VoxelShape BOTTOM = Block.box(0, 0, 0, 16, THICKNESS, 16);
	private static final VoxelShape TOP = Block.box(0, 16 - THICKNESS, 0, 16, 16, 16);

	public SlidingHatchBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(SLIDE, Direction.NORTH)
			.setValue(HALF, Half.BOTTOM)
			.setValue(OPEN, false)
			.setValue(POWERED, false)
			.setValue(VISIBLE, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(SLIDE, HALF, OPEN, POWERED, VISIBLE);
	}

	// Placement

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction face = context.getClickedFace();
		Half half = face == Direction.DOWN
			|| face != Direction.UP && context.getClickLocation().y - context.getClickedPos().getY() > .5
			? Half.TOP
			: Half.BOTTOM;
		// Slides away from whoever places it, like pushing it open
		BlockState state = defaultBlockState().setValue(SLIDE, context.getHorizontalDirection())
			.setValue(HALF, half);

		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		boolean powered = level.hasNeighborSignal(pos);
		boolean open = powered;
		for (Direction side : Iterate.horizontalDirections) {
			BlockState neighbour = level.getBlockState(pos.relative(side));
			if (neighbour.is(this) && sameGroup(state, neighbour) && neighbour.getValue(OPEN))
				open = true;
		}
		return state.setValue(POWERED, powered)
			.setValue(OPEN, open)
			.setValue(VISIBLE, !open);
	}

	@Override
	public BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(SLIDE, rotation.rotate(state.getValue(SLIDE)));
	}

	@Override
	public BlockState mirror(BlockState state, Mirror mirror) {
		return state.setValue(SLIDE, mirror.mirror(state.getValue(SLIDE)));
	}

	/**
	 * A wrench turns the way it slides, a quarter at a time.
	 */
	@Override
	public BlockState getRotatedBlockState(BlockState originalState, Direction targetedFace) {
		if (originalState.getValue(OPEN))
			return originalState;
		return originalState.setValue(SLIDE, originalState.getValue(SLIDE).getClockWise());
	}

	// Shape

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		boolean top = state.getValue(HALF) == Half.TOP;
		if (!state.getValue(OPEN))
			return top ? TOP : BOTTOM;

		// Lifted out of the block and slid across, as the renderer draws it
		double y0 = top ? 16 - THICKNESS + LIFT : -LIFT;
		Direction slide = state.getValue(SLIDE);
		double dx = slide.getStepX() * TRAVEL;
		double dz = slide.getStepZ() * TRAVEL;
		return Block.box(dx, y0, dz, 16 + dx, y0 + THICKNESS, 16 + dz);
	}

	@Override
	public VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
		return getShape(state, level, pos, CollisionContext.empty());
	}

	@Override
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}

	@Override
	public RenderShape getRenderShape(BlockState state) {
		// Open and moving hatches are drawn by their block entity
		return state.getValue(VISIBLE) ? RenderShape.MODEL : RenderShape.ENTITYBLOCK_ANIMATED;
	}

	// Opening

	@Override
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hitResult) {
		InteractionResult result = useItemOn(player.getItemInHand(hand), state, level, pos, player, hand, hitResult);
		return result != null ? result : useWithoutItem(state, level, pos, player, hitResult);
	}

	/** What using this item on the hatch does, or null to just open or close it. */
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
		Player player, InteractionHand hand, BlockHitResult hitResult) {
		return null;
	}

	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
		BlockHitResult hitResult) {
		setOpen(level, pos, !state.getValue(OPEN), player, 10);
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos,
		boolean isMoving) {
		if (level.isClientSide)
			return;
		List<BlockPos> group = collectGroup(level, pos);
		boolean powered = false;
		for (BlockPos member : group)
			powered |= level.hasNeighborSignal(member);
		if (powered == state.getValue(POWERED))
			return;

		// Power anywhere opens the whole group and losing it closes it, like a door
		for (BlockPos member : group) {
			BlockState memberState = level.getBlockState(member);
			if (memberState.getValue(POWERED) != powered)
				level.setBlock(member, memberState.setValue(POWERED, powered), 2);
		}
		setOpen(level, pos, powered, null, 2);
	}

	/**
	 * Opens or closes the hatch at {@code pos} and every hatch in its group.
	 */
	public void setOpen(Level level, BlockPos pos, boolean open, @Nullable Entity entity, int flags) {
		boolean opened = false;
		for (BlockPos member : collectGroup(level, pos)) {
			BlockState state = level.getBlockState(member);
			if (state.getValue(OPEN) == open)
				continue;
			// once for the group; closing sounds as each hatch comes to rest
			if (open && !opened) {
				opened = true;
				TrainPartRow.playOpenSound(level, member);
			}
			BlockState changed = state.setValue(OPEN, open);
			if (open)
				changed = changed.setValue(VISIBLE, false);
			level.setBlock(member, changed, flags);
			level.gameEvent(entity, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, member);
		}
	}

	/**
	 * Every hatch that opens together with the one at {@code pos}, itself
	 * included: side by side in the same layer, sliding the same way, and made
	 * of the same block.
	 */
	public static List<BlockPos> collectGroup(Level level, BlockPos pos) {
		List<BlockPos> group = new ArrayList<>();
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof SlidingHatchBlock))
			return group;

		Set<BlockPos> visited = new HashSet<>();
		Queue<BlockPos> frontier = new ArrayDeque<>();
		frontier.add(pos);
		visited.add(pos);
		while (!frontier.isEmpty() && group.size() < MAX_GROUP) {
			BlockPos current = frontier.poll();
			group.add(current);
			for (Direction side : Iterate.horizontalDirections) {
				BlockPos next = current.relative(side);
				if (visited.contains(next) || !level.isLoaded(next))
					continue;
				if (!connects(level, pos, state, next))
					continue;
				visited.add(next);
				frontier.add(next);
			}
		}
		return group;
	}

	/**
	 * Whether the hatch at {@code otherPos} belongs to the same group as the
	 * one at {@code pos}.
	 */
	public static boolean connects(BlockGetter level, BlockPos pos, BlockState state, BlockPos otherPos) {
		BlockState other = level.getBlockState(otherPos);
		return other.is(state.getBlock()) && sameGroup(state, other)
			&& CopycatMaterialBehaviour.sameMaterial(level, pos, otherPos);
	}

	public static boolean sameGroup(BlockState state, BlockState other) {
		return state.getValue(SLIDE) == other.getValue(SLIDE) && state.getValue(HALF) == other.getValue(HALF);
	}

	/**
	 * The way an open panel moves out of its block.
	 */
	public static Direction outward(BlockState state) {
		return state.getValue(HALF) == Half.TOP ? Direction.UP : Direction.DOWN;
	}

	// Block entity

	@Override
	public Class<SlidingHatchBlockEntity> getBlockEntityClass() {
		return SlidingHatchBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends SlidingHatchBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.SLIDING_HATCH.get();
	}
}
