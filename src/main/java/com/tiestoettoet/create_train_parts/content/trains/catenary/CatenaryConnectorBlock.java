package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.simibubi.create.content.decoration.girder.GirderBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Holds the contact wire. It mounts on the face of the block it was placed
 * against: on a floor, a wall or a ceiling. On a girder it stands on a brace,
 * like Create Crafts &amp; Additions' connectors do, on any face the girder
 * doesn't continue through. Under a beam, clicking it swaps the brace for a
 * hook around the beam, and back. Link connectors with catenary wire.
 */
public class CatenaryConnectorBlock extends Block implements IBE<CatenaryConnectorBlockEntity> {

	/** The way the connector points, away from the block it is mounted on. */
	public static final DirectionProperty FACING = BlockStateProperties.FACING;
	/** Clamped around a girder, rather than standing on a plain block. */
	public static final BooleanProperty GIRDER = BooleanProperty.create("girder");
	/**
	 * The way the girder it clamps runs: X or Z for a beam, Y for a pole. A
	 * connector on a plain floor or ceiling keeps the way it was placed.
	 */
	public static final EnumProperty<Axis> AXIS = BlockStateProperties.AXIS;
	/** Under a beam: hooked around it rather than on a brace. Clicking it swaps between the two. */
	public static final BooleanProperty HOOK = BooleanProperty.create("hook");

	/** Where the wire hangs under a girder: the bottom of the insulator. */
	public static final double WIRE_HEIGHT = 11 / 16d;
	/** How far the wire sits from the middle of the block, toward the block it is mounted on. */
	private static final double WIRE_INSET = 3 / 16d;

	/** The post, standing on a floor. */
	private static final VoxelShape STANDING = Block.box(6, 0, 6, 10, 5, 10);
	/** The clamp and insulator, hanging under a beam along X. */
	private static final VoxelShape CLAMPED = Shapes.or(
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
		Block.box(7, 10.9, 7, 9, 14.9, 9));
	/** The brace under a post on a girder, reaching into the girder's block. */
	private static final VoxelShape BRACE = Block.box(5, -5, 5, 11, 0, 11);

	private static final Map<BlockState, VoxelShape> SHAPES = new ConcurrentHashMap<>();

	public CatenaryConnectorBlock(Properties properties) {
		super(properties);
		// connectors placed before they could mount anywhere all hung under girders
		registerDefaultState(defaultBlockState()
			.setValue(FACING, Direction.DOWN)
			.setValue(GIRDER, true)
			.setValue(AXIS, Axis.X)
			.setValue(HOOK, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING, GIRDER, AXIS, HOOK));
	}

	/**
	 * The axis of the girder a connector on this face of it would clamp, or
	 * null if it can't: when the block is no girder, or the girder carries on
	 * through that face.
	 */
	public static Axis girderAxis(BlockState support, Direction face) {
		if (!(support.getBlock() instanceof GirderBlock))
			return null;
		boolean x = support.getValue(GirderBlock.X);
		boolean z = support.getValue(GirderBlock.Z);
		boolean pole = support.getValue(GirderBlock.AXIS) == Axis.Y
			|| support.getValue(GirderBlock.TOP) || support.getValue(GirderBlock.BOTTOM);
		if (face.getAxis().isVertical()) {
			// under or on top of a beam, or at the end of a pole
			if (support.getValue(face == Direction.UP ? GirderBlock.TOP : GirderBlock.BOTTOM))
				return null;
			if (x != z)
				return x ? Axis.X : Axis.Z;
			return pole ? Axis.Y : null;
		}
		// the side of a beam running across the face, or of a pole
		if (face.getAxis() == Axis.X ? x : z)
			return null;
		if (face.getAxis() == Axis.X ? z : x)
			return face.getAxis() == Axis.X ? Axis.Z : Axis.X;
		return pole ? Axis.Y : null;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = defaultBlockState().setValue(FACING, context.getClickedFace())
			.setValue(AXIS, context.getHorizontalDirection().getAxis())
			.setValue(HOOK, false);
		return mount(state, context.getLevel(), context.getClickedPos());
	}

	/** Fits a connector to what it is mounted on, or null if it can't stay. */
	private static BlockState mount(BlockState state, LevelReader level, BlockPos pos) {
		Direction facing = state.getValue(FACING);
		BlockPos supportPos = pos.relative(facing.getOpposite());
		Axis girder = girderAxis(level.getBlockState(supportPos), facing);
		if (girder != null)
			return state.setValue(GIRDER, true).setValue(AXIS, girder);
		if (!Block.canSupportCenter(level, supportPos, facing))
			return null;
		state = state.setValue(GIRDER, false);
		// a plain post only turns on the floor or ceiling, where the axis is horizontal
		if (facing.getAxis().isHorizontal() || state.getValue(AXIS) == Axis.Y)
			state = state.setValue(AXIS, Axis.X);
		return state;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return mount(state, level, pos) != null;
	}

	/** Refits it when the block it is mounted on changes, as a girder joins or leaves. */
	@Override
	protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState,
		LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
		if (direction != state.getValue(FACING).getOpposite())
			return state;
		BlockState mounted = mount(state, level, pos);
		return mounted == null ? Blocks.AIR.defaultBlockState() : mounted;
	}

	public static Vec3 attachPoint(BlockPos pos, BlockState state) {
		if (!state.hasProperty(FACING))
			return Vec3.atBottomCenterOf(pos).add(0, WIRE_HEIGHT, 0);
		Vec3 towardSupport = Vec3.atLowerCornerOf(state.getValue(FACING).getOpposite().getNormal());
		return Vec3.atCenterOf(pos).add(towardSupport.scale(WIRE_INSET));
	}

	/** Under a beam, where it can hang from a hook instead of its brace. */
	public static boolean canHook(BlockState state) {
		return state.getValue(GIRDER) && state.getValue(FACING) == Direction.DOWN && state.getValue(AXIS) != Axis.Y;
	}

	/** Hanging from the underside of a beam, on the hook. */
	public static boolean hooked(BlockState state) {
		return canHook(state) && state.getValue(HOOK);
	}

	/** Clicked with an empty hand: under a beam, swaps the brace and the hook. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
		BlockHitResult hit) {
		if (!canHook(state) || !player.getMainHandItem().isEmpty())
			return InteractionResult.PASS;
		toggleHook(state, level, pos);
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	/** Clicked with another connector: the same swap, rather than placing one against it. */
	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
		Player player, InteractionHand hand, BlockHitResult hit) {
		if (!canHook(state) || !(stack.getItem() instanceof BlockItem item)
			|| !(item.getBlock() instanceof CatenaryConnectorBlock))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		toggleHook(state, level, pos);
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	private static void toggleHook(BlockState state, Level level, BlockPos pos) {
		if (level.isClientSide)
			return;
		boolean hook = !state.getValue(HOOK);
		level.setBlock(pos, state.setValue(HOOK, hook), Block.UPDATE_ALL);
		level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1, hook ? .8f : 1.1f);
	}

	/** Standing on a brace against a girder. */
	public static boolean braced(BlockState state) {
		return state.getValue(GIRDER) && !hooked(state);
	}

	/**
	 * How the blockstate turns the models: [x, y] in degrees, with x applied
	 * first. The post and its brace stand on the floor; the hook hangs from above.
	 */
	public static int[] modelRotation(BlockState state) {
		Direction facing = state.getValue(FACING);
		int y = facing.getAxis().isHorizontal() ? Math.floorMod((int) facing.toYRot() + 180, 360)
			: state.getValue(AXIS) == Axis.Z ? 90 : 0;
		if (hooked(state))
			return new int[] { 0, y };
		int x = facing == Direction.UP ? 0 : facing == Direction.DOWN ? 180 : 90;
		return new int[] { x, y };
	}

	/** The model's name within models/block/connector, after the material: the hook, or the post. */
	public static String modelSuffix(BlockState state) {
		return hooked(state) ? "_girder" : "";
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.computeIfAbsent(state, s -> {
			VoxelShape base = hooked(s) ? CLAMPED : braced(s) ? Shapes.or(STANDING, BRACE) : STANDING;
			int[] rotation = modelRotation(s);
			return rotate(base, rotation[0], rotation[1]);
		});
	}

	/** Turns a shape as a blockstate turns a model: about X first, then Y, around the block's middle. */
	private static VoxelShape rotate(VoxelShape shape, int x, int y) {
		VoxelShape result = Shapes.empty();
		for (AABB box : shape.toAabbs()) {
			Vec3 a = rotate(new Vec3(box.minX, box.minY, box.minZ), x, y);
			Vec3 b = rotate(new Vec3(box.maxX, box.maxY, box.maxZ), x, y);
			result = Shapes.or(result, Shapes.create(Math.min(a.x, b.x), Math.min(a.y, b.y), Math.min(a.z, b.z),
				Math.max(a.x, b.x), Math.max(a.y, b.y), Math.max(a.z, b.z)));
		}
		return result.optimize();
	}

	private static Vec3 rotate(Vec3 point, int x, int y) {
		double px = point.x - .5, py = point.y - .5, pz = point.z - .5;
		// x = 90 turns up to north, like a piston facing north
		for (int i = 0; i < x / 90; i++) {
			double t = py;
			py = pz;
			pz = -t;
		}
		// y = 90 turns north to east, like a furnace facing east
		for (int i = 0; i < y / 90; i++) {
			double t = px;
			px = -pz;
			pz = t;
		}
		return new Vec3(px + .5, py + .5, pz + .5);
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
