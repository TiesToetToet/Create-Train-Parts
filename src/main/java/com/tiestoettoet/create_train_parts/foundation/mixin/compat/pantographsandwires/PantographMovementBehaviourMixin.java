package com.tiestoettoet.create_train_parts.foundation.mixin.compat.pantographsandwires;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.tiestoettoet.create_train_parts.content.trains.catenary.PantographMovementBehaviour;

import net.minecraft.world.phys.Vec3;

/**
 * Lets the pantographs of Create: Pantographs & Wires run our electric
 * trains. Its own wires power nothing, but raised under one of our live
 * wires, its pantograph powers the train as one of ours does.
 */
@Pseudo
@Mixin(targets = "de.mrjulsen.paw.blockentity.PantographMovementBehaviour", remap = false)
public class PantographMovementBehaviourMixin {

	/** Half its head's width; its folded head's height above the floor, and how much higher it reaches. */
	private static final double REACH = 1.25;
	private static final double HEAD = .82, MAX_RISE = 3.6;
	/** How far below its folded head a wire still counts as touching it. */
	private static final double BELOW = .5;

	@Inject(method = "tick", at = @At("HEAD"))
	private void create_train_parts$touchOurWire(MovementContext context, CallbackInfo ci) {
		// raised by a click on the moving train, which it keeps in its saved data
		if (context.position == null || context.world == null
			|| !context.blockEntityData.getBoolean("IsExpandable"))
			return;
		Vec3 base = context.position.subtract(0, .5 - (HEAD - BELOW), 0);
		if (context.world.isClientSide)
			PantographMovementBehaviour.touchClient(context, base, REACH, MAX_RISE + BELOW);
		else
			PantographMovementBehaviour.touchServer(context, base, REACH, MAX_RISE + BELOW);
	}

}
