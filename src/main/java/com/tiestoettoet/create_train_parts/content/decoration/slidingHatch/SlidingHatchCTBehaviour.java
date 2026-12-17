package com.tiestoettoet.create_train_parts.content.decoration.slidingHatch;

import javax.annotation.Nullable;

import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Joins the panels of hatches that open together into one surface.
 */
public class SlidingHatchCTBehaviour extends ConnectedTextureBehaviour.Base {

	private final CTSpriteShiftEntry shift;

	public SlidingHatchCTBehaviour(CTSpriteShiftEntry shift) {
		this.shift = shift;
	}

	@Override
	public CTSpriteShiftEntry getShift(BlockState state, Direction direction, @Nullable TextureAtlasSprite sprite) {
		return direction.getAxis().isVertical() ? shift : null;
	}

	@Override
	public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter reader, BlockPos pos,
		BlockPos otherPos, Direction face, Direction primaryOffset, Direction secondaryOffset) {
		return state.getBlock() == other.getBlock() && SlidingHatchBlock.sameGroup(state, other);
	}
}
