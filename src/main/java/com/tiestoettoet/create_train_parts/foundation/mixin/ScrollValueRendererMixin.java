package com.tiestoettoet.create_train_parts.foundation.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.AllKeys;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueRenderer;
import com.tiestoettoet.create_train_parts.foundation.blockEntity.behaviour.scrollValue.BulkScrollOptionBehaviour;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Shows the value box on every block of a bulk option group while ctrl is
 *
 * held, the way Create already does for bulk scroll values. Wraps the single
 * box call instead of replacing tick(), so other mods can still inject there.
 */
@Mixin(ScrollValueRenderer.class)
public class ScrollValueRendererMixin {

    @WrapOperation(
            method = "tick",
            remap = false,
            at = @At(
                    value = "INVOKE",
                    remap = false,
                    target = "Lcom/simibubi/create/foundation/blockEntity/behaviour/scrollValue/ScrollValueRenderer;addBox(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lcom/simibubi/create/foundation/blockEntity/behaviour/scrollValue/ScrollValueBehaviour;Z)V",
                    ordinal = 1))
    private static void create_train_parts$addBulkOptionBoxes(ClientLevel world, BlockPos pos, Direction face,
            ScrollValueBehaviour behaviour, boolean highlight, Operation<Void> original) {
        if (!(behaviour instanceof BulkScrollOptionBehaviour<?> bulkScrolling) || !AllKeys.ctrlDown()) {
            original.call(world, pos, face, behaviour, highlight);
            return;
        }

        for (SmartBlockEntity smartBlockEntity : bulkScrolling.getBulk()) {
            ScrollValueBehaviour other = smartBlockEntity.getBehaviour(ScrollValueBehaviour.TYPE);
            if (other != null)
                original.call(world, smartBlockEntity.getBlockPos(), face, other, highlight);
        }
    }
}
