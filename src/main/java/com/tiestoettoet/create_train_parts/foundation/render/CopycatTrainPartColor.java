package com.tiestoettoet.create_train_parts.foundation.render;

import javax.annotation.Nullable;

import com.tiestoettoet.create_train_parts.content.decoration.slidingDoor.CopycatSlidingDoorBlock;
import com.tiestoettoet.create_train_parts.foundation.block.copycat.CopycatMaterialBehaviour;

import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tints a copycat train part the way its copied block would be tinted.
 */
public class CopycatTrainPartColor implements BlockColor {

	@Override
	public int getColor(BlockState state, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos, int tintIndex) {
		if (level == null || pos == null)
			return GrassColor.get(0.5D, 1.0D);
		// a door keeps both halves' materials in its bottom half
		BlockState material = state.getBlock() instanceof CopycatSlidingDoorBlock
			? CopycatSlidingDoorBlock.materialAt(level, pos)
			: CopycatMaterialBehaviour.getMaterial(level, pos);
		if (material == null)
			return -1;
		return Minecraft.getInstance()
			.getBlockColors()
			.getColor(material, level, pos, tintIndex);
	}
}
