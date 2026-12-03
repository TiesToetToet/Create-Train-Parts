package com.tiestoettoet.create_train_parts.foundation.block.copycat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A train part that copies the look of another block, like Create's copycats.
 * The shared behaviour lives in {@link TrainPartCopycats}.
 */
public interface TrainPartCopycat {

	/**
	 * Whether the copied block's connected textures at {@code fromPos} may join
	 * up with whatever sits at {@code toPos}.
	 */
	boolean canConnectTexturesToward(BlockAndTintGetter level, BlockPos fromPos, BlockPos toPos, BlockState state);

	/**
	 * Parts only join up with neighbours copying the same block, so this runs
	 * whenever the copied block changes.
	 */
	void refreshConnections(Level level, BlockPos pos, BlockState state);

	/**
	 * Whether a block may be applied right now. Parts take their material while
	 * closed.
	 */
	boolean canApplyMaterial(BlockState state);
}
