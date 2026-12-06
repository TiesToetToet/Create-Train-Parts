package com.tiestoettoet.create_train_parts.foundation.mixin;

import java.util.Map;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.simibubi.create.content.trains.bogey.BogeySizes;
import com.simibubi.create.content.trains.bogey.BogeyStyle;

/**
 * The renderers only exist on the client, so this lives apart from
 * {@link BogeyStyleAccessor}.
 */
@Mixin(value = BogeyStyle.class, remap = false)
public interface BogeyStyleRendererAccessor {

    @Accessor("sizeRenderers")
    Map<BogeySizes.BogeySize, BogeyStyle.SizeRenderer> createTrainParts$getSizeRenderers();
}
