package com.tiestoettoet.create_train_parts.foundation.mixin;

import java.util.Collection;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.tiestoettoet.create_train_parts.AllCreativeModeTabs;
import com.tiestoettoet.create_train_parts.foundation.creative.CreativeSections;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/**
 * Groups the mod's creative tab under banners. Vanilla takes no empty slots in a
 * tab, so the rows for them are put in once its contents are built.
 */
@Mixin(CreativeModeTab.class)
public class CreativeModeTabMixin {

	@Shadow
	private Collection<ItemStack> displayItems;

	@Inject(method = "buildContents", at = @At("TAIL"))
	private void createTrainParts$groupIntoSections(CreativeModeTab.ItemDisplayParameters parameters, CallbackInfo ci) {
		if ((Object) this == AllCreativeModeTabs.BASE_CREATIVE_TAB.get())
			displayItems = CreativeSections.layout(displayItems);
	}

}
