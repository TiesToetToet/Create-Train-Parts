package com.tiestoettoet.create_train_parts.foundation.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlockEntity;

import net.createmod.catnip.animation.LerpedFloat;

/** Create keeps the door's animation to its own package. */
@Mixin(value = SlidingDoorBlockEntity.class, remap = false)
public interface SlidingDoorBlockEntityAccessor {

	@Accessor("animation")
	LerpedFloat createTrainParts$getAnimation();
}
