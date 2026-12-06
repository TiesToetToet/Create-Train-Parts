package com.tiestoettoet.create_train_parts.foundation.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.simibubi.create.content.trains.entity.CarriageCouplingRenderer;
import com.tiestoettoet.create_train_parts.content.trains.bogey.JacobsBogey;

/**
 * Carriages joined by a Jacobs bogie share it, so there is no coupling to
 * draw between them. Create already skips couplings without an anchor.
 */
@Mixin(value = CarriageCouplingRenderer.class, remap = false)
public class CarriageCouplingRendererMixin {

    @ModifyExpressionValue(
            method = "renderAll",
            at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/data/Couple;getSecond()Ljava/lang/Object;", ordinal = 0))
    private static Object create_train_parts$skipJacobsCoupling(Object anchor,
            @Local(ordinal = 0) CarriageBogey bogey) {
        return JacobsBogey.read(bogey.bogeyData) != null ? null : anchor;
    }
}
