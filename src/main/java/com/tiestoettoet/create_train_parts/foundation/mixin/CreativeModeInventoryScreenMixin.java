package com.tiestoettoet.create_train_parts.foundation.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.tiestoettoet.create_train_parts.AllCreativeModeTabs;
import com.tiestoettoet.create_train_parts.foundation.creative.CreativeSectionBanners;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;

/** The group banners in the mod's creative tab, drawn with the screen's labels. */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin {

	@Shadow
	private static CreativeModeTab selectedTab;
	@Shadow
	private float scrollOffs;

	@Inject(method = "renderLabels", at = @At("TAIL"))
	private void createTrainParts$renderBanners(GuiGraphics graphics, int mouseX, int mouseY, CallbackInfo ci) {
		if (selectedTab != AllCreativeModeTabs.BASE_CREATIVE_TAB.get())
			return;
		CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) (Object) this;
		CreativeSectionBanners.render(screen.getMenu(), scrollOffs, graphics);
	}

}
