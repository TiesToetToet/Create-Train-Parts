package com.tiestoettoet.create_train_parts.content.decoration.trainSlide;

import java.util.Map;

import javax.annotation.Nullable;

import com.tiestoettoet.create_train_parts.foundation.block.copycat.TrainPartCopycat;
import com.tiestoettoet.create_train_parts.foundation.block.copycat.TrainPartCopycats;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A train slide that takes on the look of any full block applied to it.
 */
public class CopycatTrainSlideBlock extends TrainSlideBlock implements TrainPartCopycat {

	public CopycatTrainSlideBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
		Player player, InteractionHand hand, BlockHitResult hitResult) {
		ItemInteractionResult result = TrainPartCopycats.useItemOn(stack, state, level, pos, player, hand, hitResult);
		return result != null ? result : super.useItemOn(stack, state, level, pos, player, hand, hitResult);
	}

	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		InteractionResult result = TrainPartCopycats.removeMaterial(state, context);
		return result != null ? result : super.onSneakWrenched(state, context);
	}

	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
		super.onPlace(state, level, pos, oldState, isMoving);
		// Placement works out connections before this block has a material to
		// compare, so check again now that it has one
		if (!level.isClientSide() && !oldState.is(this))
			refreshConnections(level, pos, state);
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		TrainPartCopycats.onRemove(state, level, pos, newState, isMoving);
		super.onRemove(state, level, pos, newState, isMoving);
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		TrainPartCopycats.playerWillDestroy(level, pos, player);
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	public BlockState getAppearance(BlockState state, BlockAndTintGetter level, BlockPos pos, Direction side,
		@Nullable BlockState queryState, @Nullable BlockPos queryPos) {
		return TrainPartCopycats.getAppearance(state, level, pos);
	}

	@Override
	public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
		return TrainPartCopycats.getSoundType(super.getSoundType(state, level, pos, entity), level, pos);
	}

	@Override
	public boolean canApplyMaterial(BlockState state) {
		return !state.getValue(OPEN);
	}

	@Override
	public boolean canConnectTexturesToward(BlockAndTintGetter level, BlockPos fromPos, BlockPos toPos,
		BlockState state) {
		BlockState toState = level.getBlockState(toPos);
		return toState.is(this) && toState.getValue(FACING) == state.getValue(FACING);
	}

	@Override
	public void refreshConnections(Level level, BlockPos pos, BlockState state) {
		Map<String, Map<String, Object>> neighbors = getNeighbors(level, pos);
		refresh(level, pos);
		refresh(level, (BlockPos) neighbors.get("left").get("pos"));
		refresh(level, (BlockPos) neighbors.get("right").get("pos"));
		syncRow(level, pos);
	}

	private static void refresh(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof TrainSlideBlock))
			return;
		BlockState connected = getState(state, pos, level, state.getValue(FACING), "refreshConnections");
		if (connected != state)
			level.setBlock(pos, connected, 3);
	}
}
