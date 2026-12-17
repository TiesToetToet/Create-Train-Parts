package com.tiestoettoet.create_train_parts.foundation.mixin.compat.moderntrainparts;

import java.util.Map;
import java.util.WeakHashMap;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryNetwork;
import com.tiestoettoet.create_train_parts.content.trains.catenary.PantographMovementBehaviour;

import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Lets the pantographs of Modern Train Parts run under our wires. Raised under
 * a live one, a pantograph powers its train as under its own wires, and the
 * train puts a load on our wire's generators like one of ours does.
 */
@Mixin(targets = "com.dugkse.moderntrainparts.content.pantograph.PantographMovementBehaviour", remap = false)
public class PantographMovementBehaviourMixin {

	/** How far sideways and up its raised head reaches: to the bottom of the block two above. */
	private static final double REACH = 1;
	private static final double MAX_RISE = 2.5;
	/** When each train last drew from our wire, so one with two pantographs draws once a tick. */
	private static final Map<Train, Long> LAST_DRAW = new WeakHashMap<>();

	@Shadow
	public static LerpedFloat getAnimation(MovementContext context) {
		throw new AssertionError();
	}

	@Inject(method = "findPowerTransfer", at = @At("RETURN"), cancellable = true)
	private void create_train_parts$touchOurWire(MovementContext context, BlockPos pos,
		CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() || getAnimation(context).getValue() < 1)
			return;
		if (create_train_parts$contact(context) != null)
			cir.setReturnValue(true);
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void create_train_parts$drawFromOurWire(MovementContext context, CallbackInfo ci) {
		if (!context.data.contains("touches_power")
			|| !(context.contraption.entity instanceof CarriageContraptionEntity entity)
			|| entity.getCarriage() == null)
			return;
		CatenaryNetwork.Contact contact = create_train_parts$contact(context);
		if (contact == null)
			return;
		Train train = entity.getCarriage().train;
		long time = context.world.getGameTime();
		Long last = LAST_DRAW.put(train, time);
		if (last != null && last == time)
			return;
		double load = PantographMovementBehaviour.trainLoad(train);
		if (load > 0)
			CatenaryNetwork.get((ServerLevel) context.world).addLoad(contact, load, time);
	}

	private static CatenaryNetwork.Contact create_train_parts$contact(MovementContext context) {
		if (context.position == null || !(context.world instanceof ServerLevel level))
			return null;
		Vec3 base = context.position.subtract(0, .5, 0);
		return CatenaryNetwork.get(level).findContact(base, REACH, MAX_RISE);
	}

}
