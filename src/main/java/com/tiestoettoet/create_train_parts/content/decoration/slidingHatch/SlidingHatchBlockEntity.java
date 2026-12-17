package com.tiestoettoet.create_train_parts.content.decoration.slidingHatch;

import java.util.List;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.tiestoettoet.create_train_parts.foundation.block.copycat.CopycatMaterialBehaviour;
import com.tiestoettoet.create_train_parts.foundation.block.copycat.TrainPartCopycat;

import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;

public class SlidingHatchBlockEntity extends SmartBlockEntity {

	final LerpedFloat animation;
	/** Keeps drawing the moving panel for a moment after the block model shows again. */
	int bridgeTicks;

	public SlidingHatchBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		animation = LerpedFloat.linear()
			.startWithValue(isOpen(state) ? 1 : 0);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		if (getBlockState().getBlock() instanceof TrainPartCopycat)
			behaviours.add(new CopycatMaterialBehaviour(this));
	}

	@Override
	public ModelData getModelData() {
		CopycatMaterialBehaviour material = getBehaviour(CopycatMaterialBehaviour.TYPE);
		return material == null ? super.getModelData() : material.getModelData();
	}

	@Override
	public void tick() {
		super.tick();
		boolean open = isOpen(getBlockState());
		boolean wasSettled = animation.settled();
		animation.chase(open ? 1 : 0, .15f, LerpedFloat.Chaser.LINEAR);
		animation.tickChaser();

		if (level.isClientSide()) {
			if (bridgeTicks < 2 && open)
				bridgeTicks++;
			else if (bridgeTicks > 0 && !open && isVisible(getBlockState()))
				bridgeTicks--;
			return;
		}

		// Once closed all the way, the block model takes over again
		if (!open && !wasSettled && animation.settled() && !isVisible(getBlockState())) {
			level.setBlock(worldPosition, getBlockState().setValue(SlidingHatchBlock.VISIBLE, true), 3);
			level.playSound(null, worldPosition, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, .5f, 1);
		}
	}

	@Override
	protected AABB createRenderBoundingBox() {
		// The panel slides into the next block
		return super.createRenderBoundingBox().inflate(1);
	}

	boolean shouldRenderSpecial(BlockState state) {
		return !isVisible(state) || bridgeTicks != 0;
	}

	static boolean isVisible(BlockState state) {
		return state.getOptionalValue(SlidingHatchBlock.VISIBLE)
			.orElse(true);
	}

	public static boolean isOpen(BlockState state) {
		return state.getOptionalValue(SlidingHatchBlock.OPEN)
			.orElse(false);
	}
}
