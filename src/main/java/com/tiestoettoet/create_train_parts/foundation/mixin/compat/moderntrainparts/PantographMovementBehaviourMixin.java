package com.tiestoettoet.create_train_parts.foundation.mixin.compat.moderntrainparts;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryNetwork;
import com.tiestoettoet.create_train_parts.content.trains.catenary.PantographMovementBehaviour;

import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Lets the pantographs of Modern Train Parts run under our wires. Raised under
 * a live one, a pantograph powers its train as under its own wires, runs one
 * of our electric trains like our pantographs do, and puts the train's load
 * on the wire's generators.
 */
@Pseudo
@Mixin(targets = "com.dugkse.moderntrainparts.content.pantograph.PantographMovementBehaviour", remap = false)
public class PantographMovementBehaviourMixin {

	/** How far sideways and up its raised head reaches: to the bottom of the block two above. */
	private static final double REACH = 1;
	private static final double MAX_RISE = 2.5;

	@Shadow
	public static LerpedFloat getAnimation(MovementContext context) {
		throw new AssertionError();
	}

	@Inject(method = "findPowerTransfer", at = @At("RETURN"), cancellable = true)
	private void create_train_parts$touchOurWire(MovementContext context, BlockPos pos,
		CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() || getAnimation(context).getValue() < 1
			|| context.position == null || !(context.world instanceof ServerLevel level))
			return;
		if (CatenaryNetwork.get(level).findContact(base(context), REACH, MAX_RISE) != null)
			cir.setReturnValue(true);
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void create_train_parts$drawFromOurWire(MovementContext context, CallbackInfo ci) {
		if (context.position == null || context.world == null || getAnimation(context).getValue() < 1)
			return;
		if (context.world.isClientSide)
			PantographMovementBehaviour.touchClient(context, base(context), REACH, MAX_RISE);
		else
			PantographMovementBehaviour.touchServer(context, base(context), REACH, MAX_RISE);
	}

	private static Vec3 base(MovementContext context) {
		return context.position.subtract(0, .5, 0);
	}

}
