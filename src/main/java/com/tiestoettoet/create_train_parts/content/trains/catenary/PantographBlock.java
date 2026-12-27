package com.tiestoettoet.create_train_parts.content.trains.catenary;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.createmod.catnip.math.VoxelShaper;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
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
	/** Raised for show: the base and the arms half way up, for a head one and two blocks wide. */
	private static final VoxelShaper[] RAISED_SHAPES = { raisedShape(1), raisedShape(2) };

	private static VoxelShaper raisedShape(int width) {
		return VoxelShaper.forHorizontal(Shapes.or(SHAPE.get(Direction.NORTH),
			Pantograph.raisedShape(Pantograph.showAngle(width), width)), Direction.NORTH);
	}

	/** A placed pantograph with its arms raised, just for show. */
	public static final BooleanProperty RAISED = BooleanProperty.create("raised");

	/** How many blocks wide the contact strips of its head are, changed with a wrench. */
	public static final IntegerProperty WIDTH = IntegerProperty.create("width", 1, 2);

	private final boolean wooden;

	public PantographBlock(Properties properties) {
		this(properties, false);
	}

	public PantographBlock(Properties properties, boolean wooden) {
		super(properties);
		this.wooden = wooden;
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(RAISED, false)
			.setValue(WIDTH, 1));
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
		super.createBlockStateDefinition(builder.add(FACING, RAISED, WIDTH));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return (state.getValue(RAISED) ? RAISED_SHAPES[state.getValue(WIDTH) - 1] : SHAPE).get(state.getValue(FACING));
	}

	/**
	 * Holding something, the item is used instead, so a wrench changes the
	 * width rather than raising the arms.
	 */
	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
		Player player, InteractionHand hand, BlockHitResult hitResult) {
		return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
			: ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
	}

	/** Clicked with an empty hand, it raises or folds its arms, just for show. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
		BlockHitResult hitResult) {
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		boolean raised = !state.getValue(RAISED);
		level.setBlock(pos, state.setValue(RAISED, raised), Block.UPDATE_ALL);
		level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, .6f, raised ? .8f : 1.1f);
		return InteractionResult.SUCCESS;
	}

	/**
	 * A wrench switches the head between one and two blocks wide, rather than
	 * turning the pantograph: it faces the way it is put down.
	 */
	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		Level level = context.getLevel();
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		BlockPos pos = context.getClickedPos();
		level.setBlock(pos, state.cycle(WIDTH), Block.UPDATE_ALL);
		IWrenchable.playRotateSound(level, pos);
		return InteractionResult.SUCCESS;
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
