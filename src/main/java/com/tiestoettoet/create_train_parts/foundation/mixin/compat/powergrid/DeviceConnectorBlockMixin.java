package com.tiestoettoet.create_train_parts.foundation.mixin.compat.powergrid;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryConnectorBlock;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryGeneratorBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Create: Power Grid's device connector feeds its electricity, as energy, to
 * the block it sits on, but only sits on a solid face. Our generators and
 * connectors take energy to power the wire, yet their faces are open, so it
 * may sit on them anyway.
 */
@Pseudo
@Mixin(targets = "org.patryk3211.powergrid.electricity.deviceconnector.DeviceConnectorBlock", remap = false)
public class DeviceConnectorBlockMixin {

	@Inject(method = "canSupport", at = @At("HEAD"), cancellable = true)
	private static void create_train_parts$supportCatenary(LevelReader world, BlockPos pos, BlockState state,
		Direction side, CallbackInfoReturnable<Boolean> cir) {
		if (state.getBlock() instanceof CatenaryGeneratorBlock || state.getBlock() instanceof CatenaryConnectorBlock)
			cir.setReturnValue(true);
	}

}
