package com.tiestoettoet.create_train_parts.content.trains.turntable;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The turntable bearing. Goes two below the middle of a straight track, a
 * deck block between. Made active with an empty hand and turned by a shaft
 * from below, it lifts the track around it, what is glued to it and a train
 * standing on it, turns them and lays them down again further on.
 */
public class TrackTurntableBlock extends KineticBlock implements IBE<TrackTurntableBlockEntity> {

	public static final MapCodec<TrackTurntableBlock> CODEC = simpleCodec(TrackTurntableBlock::new);

	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

	public TrackTurntableBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends Block> codec() {
		return CODEC;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	/** An empty hand makes it active, or, active, sends it back to where it was made active. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
		BlockHitResult hitResult) {
		// a held block falls through to here too: only a truly empty hand counts
		if (!player.getMainHandItem().isEmpty() || !player.mayBuild() || player.isShiftKeyDown())
			return InteractionResult.PASS;
		TrackTurntableBlockEntity be = getBlockEntity(level, pos);
		if (be == null || !be.canToggle())
			return InteractionResult.PASS;
		if (!level.isClientSide)
			be.toggleActive();
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		return face == Direction.DOWN;
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		return Axis.Y;
	}

	@Override
	public Class<TrackTurntableBlockEntity> getBlockEntityClass() {
		return TrackTurntableBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends TrackTurntableBlockEntity> getBlockEntityType() {
		return TrackTurntableFeature.TURNTABLE_ENTITY.get();
	}

}
