package com.tiestoettoet.create_train_parts.content.decoration.slidingDoor;

import net.minecraft.world.level.block.Block;

import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import java.util.List;

import java.util.ArrayList;

import javax.annotation.Nullable;

import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlock;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlockEntity;
import com.tiestoettoet.create_train_parts.AllBlockEntityTypes;
import com.tiestoettoet.create_train_parts.foundation.block.copycat.CopycatMaterialBehaviour;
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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Create's sliding or folding door with a frame that takes on the look of any
 * full block applied to it. The windows stay glass. Each half has its own
 * material; holding Control, a click goes to both. Only the bottom half has a
 * block entity, so it keeps the top half's material too.
 */
public class CopycatSlidingDoorBlock extends SlidingDoorBlock implements TrainPartCopycat {

	public CopycatSlidingDoorBlock(Properties properties, boolean folds) {
		super(properties, TRAIN_SET_TYPE.get(), folds);
	}

	public static CopycatSlidingDoorBlock sliding(Properties properties) {
		return new CopycatSlidingDoorBlock(properties, false);
	}

	public static CopycatSlidingDoorBlock folding(Properties properties) {
		return new CopycatSlidingDoorBlock(properties, true);
	}

	/** The half holding the block entity, and with it the material. */
	public static BlockPos materialPos(BlockState state, BlockPos pos) {
		return state.hasProperty(HALF) && state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
	}

	/** The material of the half at this position, kept by the bottom half's block entity. */
	@Nullable
	public static CopycatMaterialBehaviour behaviour(BlockGetter level, BlockPos pos, BlockState state) {
		if (!state.hasProperty(HALF))
			return null;
		return BlockEntityBehaviour.get(level, materialPos(state, pos),
			CopycatSlidingDoorBlockEntity.materialType(state.getValue(HALF)));
	}

	/**
	 * The clicked half's material, and with Control held the other half's
	 * after it.
	 */
	private static List<CopycatMaterialBehaviour> targets(BlockGetter level, BlockPos pos, BlockState state,
		@Nullable Player player) {
		List<CopycatMaterialBehaviour> targets = new ArrayList<>(2);
		CopycatMaterialBehaviour clicked = behaviour(level, pos, state);
		if (clicked == null)
			return targets;
		targets.add(clicked);
		if (player != null && BothHalvesPacket.bothHalves(player)) {
			DoubleBlockHalf other = state.getValue(HALF) == DoubleBlockHalf.UPPER ? DoubleBlockHalf.LOWER
				: DoubleBlockHalf.UPPER;
			CopycatMaterialBehaviour otherHalf = BlockEntityBehaviour.get(level, materialPos(state, pos),
				CopycatSlidingDoorBlockEntity.materialType(other));
			if (otherHalf != null)
				targets.add(otherHalf);
		}
		return targets;
	}

	/**
	 * The material as one half shows it, or null when there is no copycat door
	 * there. A copied block with two halves itself, such as a door, gives each
	 * half of this door its matching half.
	 */
	@Nullable
	public static BlockState materialAt(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		CopycatMaterialBehaviour behaviour = behaviour(level, pos, state);
		if (behaviour == null)
			return null;
		return forHalf(behaviour.getMaterial(), state.getValue(HALF));
	}

	public static BlockState forHalf(BlockState material, DoubleBlockHalf half) {
		return material.hasProperty(HALF) ? material.setValue(HALF, half) : material;
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
		Player player, InteractionHand hand, BlockHitResult hitResult) {
		ItemInteractionResult result = TrainPartCopycats.useItemOn(stack, state, level, materialPos(state, pos),
			player, hand, hitResult, targets(level, pos, state, player));
		return result != null ? result : super.useItemOn(stack, state, level, pos, player, hand, hitResult);
	}

	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		BlockPos pos = context.getClickedPos();
		InteractionResult result = TrainPartCopycats.removeMaterial(state, context, materialPos(state, pos),
			targets(context.getLevel(), pos, state, context.getPlayer()));
		return result != null ? result : super.onSneakWrenched(state, context);
	}

	/** Both halves' items drop with the bottom half, which keeps them. Doors being moved keep them. */
	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		if (!isMoving && !state.is(newState.getBlock()) && !level.isClientSide()
			&& state.getValue(HALF) == DoubleBlockHalf.LOWER)
			for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
				CopycatMaterialBehaviour behaviour =
					BlockEntityBehaviour.get(level, pos, CopycatSlidingDoorBlockEntity.materialType(half));
				if (behaviour != null && !behaviour.getConsumedItem().isEmpty())
					Block.popResource(level, pos, behaviour.getConsumedItem());
			}
		super.onRemove(state, level, pos, newState, isMoving);
	}

	/** Creative players get neither half's item back when breaking. */
	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (player.isCreative())
			for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
				CopycatMaterialBehaviour behaviour = BlockEntityBehaviour.get(level, materialPos(state, pos),
					CopycatSlidingDoorBlockEntity.materialType(half));
				if (behaviour != null)
					behaviour.setMaterial(behaviour.getMaterial(), ItemStack.EMPTY);
			}
		return super.playerWillDestroy(level, pos, state, player);
	}

	/**
	 * The material, but only to another copycat door, such as this door's
	 * other half: a door joins its textures up and down and to doors beside
	 * it, so other blocks would try to join theirs to an edge that does not
	 * join back. They see the door itself.
	 */
	@Override
	public BlockState getAppearance(BlockState state, BlockAndTintGetter level, BlockPos pos, Direction side,
		@Nullable BlockState queryState, @Nullable BlockPos queryPos) {
		if (queryState != null && !queryState.is(this))
			return state;
		BlockState material = materialAt(level, pos);
		return material == null ? state : material;
	}

	@Override
	public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
		CopycatMaterialBehaviour behaviour = behaviour(level, pos, state);
		if (behaviour == null || !behaviour.hasCustomMaterial())
			return super.getSoundType(state, level, pos, entity);
		return behaviour.getMaterial().getSoundType();
	}

	@Override
	public boolean canApplyMaterial(BlockState state) {
		return !state.getValue(OPEN);
	}

	@Override
	public boolean canConnectTexturesToward(BlockAndTintGetter level, BlockPos fromPos, BlockPos toPos,
		BlockState state) {
		BlockState toState = level.getBlockState(toPos);
		if (!toState.is(this) || toState.getValue(FACING) != state.getValue(FACING))
			return false;
		BlockState material = materialAt(level, fromPos);
		BlockState otherMaterial = materialAt(level, toPos);
		return material != null && otherMaterial != null && material.getBlock() == otherMaterial.getBlock();
	}

	@Override
	public void refreshConnections(Level level, BlockPos pos, BlockState state) {
		// The top half has no block entity of its own and its material is kept
		// below, so it has to be drawn again too. Neighbouring doors join up
		// their textures when they are next drawn.
		BlockPos above = pos.above();
		level.sendBlockUpdated(above, level.getBlockState(above), level.getBlockState(above), UPDATE_CLIENTS);
	}

	@Override
	public BlockEntityType<? extends SlidingDoorBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.COPYCAT_SLIDING_DOOR.get();
	}
}
