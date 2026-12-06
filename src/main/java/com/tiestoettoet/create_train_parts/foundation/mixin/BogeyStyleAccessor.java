package com.tiestoettoet.create_train_parts.foundation.mixin;

import java.util.Map;
import java.util.function.Supplier;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.simibubi.create.content.trains.bogey.AbstractBogeyBlock;
import com.simibubi.create.content.trains.bogey.BogeySizes;
import com.simibubi.create.content.trains.bogey.BogeyStyle;

@Mixin(value = BogeyStyle.class, remap = false)
public interface BogeyStyleAccessor {

    @Accessor("sizes")
    Map<BogeySizes.BogeySize, Supplier<? extends AbstractBogeyBlock<?>>> createTrainParts$getSizes();
}
