package com.tiestoettoet.create_train_parts.foundation.block.copycat;

import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.AllTags.AllBlockTags;
import com.simibubi.create.content.decoration.copycat.CopycatBlock;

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
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Copycat handling shared by the train step, slide and sliding window, which
 * each extend their regular block instead of Create's {@link CopycatBlock}.
 */
public final class TrainPartCopycats {

	private TrainPartCopycats() {
	}

	/**
	 * Applies the held block, or returns null when the click should be handled
	 * as a regular one.
	 */
	@Nullable
	public static ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
		Player player, InteractionHand hand, BlockHitResult hitResult) {
		CopycatMaterialBehaviour behaviour = CopycatMaterialBehaviour.get(level, pos);
		return behaviour == null ? null
			: useItemOn(stack, state, level, pos, player, hand, hitResult, List.of(behaviour));
	}

	/**
	 * As above, for a part with more than one material, like the two halves
	 * of a door: the held block goes on each of them still without one, one
	 * item each. Once all have one, the first is turned instead, and the
	 * others holding the same block are set to the same turn.
	 */
	@Nullable
	public static ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
		Player player, InteractionHand hand, BlockHitResult hitResult, List<CopycatMaterialBehaviour> targets) {
		if (!(state.getBlock() instanceof TrainPartCopycat copycat))
			return null;
		if (targets.isEmpty() || !copycat.canApplyMaterial(state))
			return null;
		List<CopycatMaterialBehaviour> empty = targets.stream()
			.filter(behaviour -> !behaviour.hasCustomMaterial())
			.toList();
		if (empty.isEmpty())
			return rotateMaterial(targets, stack, level, pos);

		BlockState material = getAcceptedBlockState(level, pos, stack, hitResult.getDirection());
		if (material == null)
			return null;
		if (level.isClientSide())
			return ItemInteractionResult.SUCCESS;

		for (CopycatMaterialBehaviour behaviour : empty) {
			if (stack.isEmpty())
				break;
			behaviour.setMaterial(material, stack);
			if (!player.isCreative())
				stack.shrink(1);
		}
		if (stack.isEmpty())
			player.setItemInHand(hand, ItemStack.EMPTY);
		copycat.refreshConnections(level, pos, state);
		level.playSound(null, pos, material.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1, .75f);
		return ItemInteractionResult.SUCCESS;
	}

	/**
	 * Clicking with the copied block itself turns it, like Create's copycats.
	 * Any other block, even a similar one, is a regular click.
	 */
	@Nullable
	private static ItemInteractionResult rotateMaterial(List<CopycatMaterialBehaviour> targets, ItemStack stack,
		Level level, BlockPos pos) {
		CopycatMaterialBehaviour first = targets.getFirst();
		if (!(stack.getItem() instanceof BlockItem blockItem) || !first.getMaterial().is(blockItem.getBlock()))
			return null;
		BlockState rotated = first.cycledMaterial();
		if (rotated == null)
			return null;
		if (level.isClientSide())
			return ItemInteractionResult.SUCCESS;

		for (CopycatMaterialBehaviour behaviour : targets)
			if (behaviour.getMaterial().is(blockItem.getBlock()))
				behaviour.setMaterial(rotated, behaviour.getConsumedItem());
		level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, .75f, .95f);
		return ItemInteractionResult.SUCCESS;
	}

	/**
	 * Takes the applied block off again. Returns null when there is nothing to
	 * remove, so the wrench picks the block up as usual.
	 */
	@Nullable
	public static InteractionResult removeMaterial(BlockState state, UseOnContext context) {
		return removeMaterial(state, context, context.getClickedPos());
	}

	/**
	 * As above, for a part that keeps its material at another position than
	 * the one clicked, like the top half of a door.
	 */
	@Nullable
	public static InteractionResult removeMaterial(BlockState state, UseOnContext context, BlockPos pos) {
		CopycatMaterialBehaviour behaviour = CopycatMaterialBehaviour.get(context.getLevel(), pos);
		return behaviour == null ? null : removeMaterial(state, context, pos, List.of(behaviour));
	}

	/** As above, taking the material off each of these that has one. */
	@Nullable
	public static InteractionResult removeMaterial(BlockState state, UseOnContext context, BlockPos pos,
		List<CopycatMaterialBehaviour> targets) {
		Level level = context.getLevel();
		List<CopycatMaterialBehaviour> applied = targets.stream()
			.filter(CopycatMaterialBehaviour::hasCustomMaterial)
			.toList();
		if (applied.isEmpty())
			return null;
		if (level.isClientSide())
			return InteractionResult.SUCCESS;

		Player player = context.getPlayer();
		for (CopycatMaterialBehaviour behaviour : applied) {
			if (player != null && !player.isCreative())
				player.getInventory().placeItemBackInInventory(behaviour.getConsumedItem());
			level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(behaviour.getMaterial()));
			behaviour.clearMaterial();
		}
		if (state.getBlock() instanceof TrainPartCopycat copycat)
			copycat.refreshConnections(level, pos, state);
		level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, .75f, 1);
		return InteractionResult.SUCCESS;
	}

	/**
	 * Drops the applied item when the block is broken. Blocks being moved into
	 * a contraption keep it.
	 */
	public static void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		if (isMoving || state.is(newState.getBlock()) || level.isClientSide())
			return;
		CopycatMaterialBehaviour behaviour = CopycatMaterialBehaviour.get(level, pos);
		if (behaviour != null && !behaviour.getConsumedItem().isEmpty())
			Block.popResource(level, pos, behaviour.getConsumedItem());
	}

	/**
	 * Creative players should not get the applied item back when breaking.
	 */
	public static void playerWillDestroy(Level level, BlockPos pos, Player player) {
		if (!player.isCreative())
			return;
		CopycatMaterialBehaviour behaviour = CopycatMaterialBehaviour.get(level, pos);
		if (behaviour != null)
			behaviour.setMaterial(behaviour.getMaterial(), ItemStack.EMPTY);
	}

	public static BlockState getAppearance(BlockState state, BlockGetter level, BlockPos pos) {
		BlockState material = CopycatMaterialBehaviour.getMaterial(level, pos);
		return material == null ? state : material;
	}

	public static SoundType getSoundType(SoundType fallback, LevelReader level, BlockPos pos) {
		CopycatMaterialBehaviour behaviour = CopycatMaterialBehaviour.get(level, pos);
		if (behaviour == null || !behaviour.hasCustomMaterial())
			return fallback;
		return behaviour.getMaterial().getSoundType();
	}

	/**
	 * Same rules as Create's copycats: full, solid blocks only, unless tagged
	 * otherwise.
	 */
	@Nullable
	public static BlockState getAcceptedBlockState(Level level, BlockPos pos, ItemStack item, Direction face) {
		if (!(item.getItem() instanceof BlockItem blockItem))
			return null;

		Block block = blockItem.getBlock();
		if (block instanceof CopycatBlock || block instanceof TrainPartCopycat)
			return null;

		BlockState applied = block.defaultBlockState();
		if (!AllBlockTags.COPYCAT_ALLOW.matches(block)) {
			if (AllBlockTags.COPYCAT_DENY.matches(block))
				return null;
			if (block instanceof EntityBlock || block instanceof StairBlock)
				return null;

			VoxelShape shape = applied.getShape(level, pos);
			if (shape.isEmpty() || !shape.bounds().equals(Shapes.block().bounds()))
				return null;
			if (applied.getCollisionShape(level, pos).isEmpty())
				return null;
		}

		Axis axis = face.getAxis();
		if (applied.hasProperty(BlockStateProperties.FACING))
			applied = applied.setValue(BlockStateProperties.FACING, face);
		if (applied.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && axis != Axis.Y)
			applied = applied.setValue(BlockStateProperties.HORIZONTAL_FACING, face);
		if (applied.hasProperty(BlockStateProperties.AXIS))
			applied = applied.setValue(BlockStateProperties.AXIS, axis);
		if (applied.hasProperty(BlockStateProperties.HORIZONTAL_AXIS) && axis != Axis.Y)
			applied = applied.setValue(BlockStateProperties.HORIZONTAL_AXIS, axis);
		return applied;
	}
}
