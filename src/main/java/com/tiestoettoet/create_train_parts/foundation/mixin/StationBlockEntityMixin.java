package com.tiestoettoet.create_train_parts.foundation.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.trains.bogey.AbstractBogeyBlock;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.track.ITrackBlock;
import com.tiestoettoet.create_train_parts.content.trains.bogey.JacobsBogeyBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Create wants consecutive bogeys at least three blocks apart, because its
 * bogeys reach a block either side. Jacobs bogeys are single axle bogeys that
 * stay within their own block, so two in a row may sit two blocks apart,
 * leaving a one block gap between the carriages. Also names the bogey size a
 * click with casing cycles to.
 */
@Mixin(StationBlockEntity.class)
public abstract class StationBlockEntityMixin {

	@Shadow(remap = false)
	AbstractBogeyBlock<?>[] bogeyTypes;

	@Shadow(remap = false)
	int[] bogeyLocations;

	@Shadow(remap = false)
	int bogeyCount;

	/**
	 * Placing a bogey with casing is refused within two blocks of another one.
	 * Two blocks from a Jacobs bogey is fine, so the new bogey can be made a
	 * Jacobs bogey too. Left as any other bogey, assembly still refuses it.
	 */
	@ModifyReturnValue(method = "isValidBogeyOffset", remap = false, at = @At(value = "RETURN", remap = false))
	private boolean create_train_parts$allowBogeyNextToJacobs(boolean valid, @Local(argsOnly = true) int offset) {
		if (valid || bogeyCount == 0 || offset <= 0 || bogeyLocations == null)
			return valid;
		for (int k = 0; k < bogeyLocations.length; k++) {
			int location = bogeyLocations[k];
			if (location == -1)
				break;
			int distance = Math.abs(offset - location);
			if (distance < 2 || distance == 2 && !(bogeyTypes[k] instanceof JacobsBogeyBlock))
				return false;
		}
		return true;
	}

	@ModifyExpressionValue(method = "assemble", remap = false,
		at = @At(value = "CONSTANT", args = "intValue=3", ordinal = 0, remap = false))
	private int create_train_parts$allowCloserJacobsBogeys(int minimumSpacing, @Local(name = "i") int index) {
		if (index > 0 && bogeyTypes[index] instanceof JacobsBogeyBlock
			&& bogeyTypes[index - 1] instanceof JacobsBogeyBlock)
			return 2;
		return minimumSpacing;
	}

	/**
	 * Clicking a bogey with casing cycles its size without saying which one it
	 * became, so name it above the hotbar.
	 */
	@Inject(method = "trackClicked", remap = false, at = @At(value = "INVOKE", remap = false,
		target = "Lcom/simibubi/create/content/equipment/wrench/IWrenchable;playRotateSound(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"))
	private void create_train_parts$showSelectedBogey(Player player, InteractionHand hand, ITrackBlock track,
		BlockState state, BlockPos pos, CallbackInfoReturnable<Boolean> cir,
		@Local(name = "blockState") BlockState oldBlock, @Local(name = "newBlock") BlockState newBlock) {
		// Create already says so when there was nothing to cycle to
		if (player.level().isClientSide() || newBlock.is(oldBlock.getBlock())
			|| !(newBlock.getBlock() instanceof AbstractBogeyBlock<?> bogey))
			return;
		String size = bogey.getSize().id().getPath();
		player.displayClientMessage(Component.translatable("create_train_parts.bogey.selected",
			Component.translatableWithFallback("create_train_parts.bogey.size." + size, size)), true);
	}
}
