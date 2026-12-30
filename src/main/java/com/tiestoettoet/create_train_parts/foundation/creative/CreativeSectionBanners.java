package com.tiestoettoet.create_train_parts.foundation.creative;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;

/** Draws the group banners over the empty rows left for them in the creative tab. */
public final class CreativeSectionBanners {

	private static final int WIDTH = 162;
	private static final int HEIGHT = 18;
	private static final int VISIBLE_ROWS = 5;
	private static final int TITLE = 0xFFFFE6A0;
	private static final int TITLE_OUTLINE = 0xFF28180E;
	private static final int PLATE = 0xBE221816;
	private static final int PLATE_EDGE = 0xC896785A;

	private CreativeSectionBanners() {}

	/** In the screen's own coordinates, as its labels are drawn: over the slots, under the tooltips. */
	public static void render(CreativeModeInventoryScreen.ItemPickerMenu menu, float scrollOffs, GuiGraphics graphics) {
		// as the menu scrolls: the first row shown
		int rows = (menu.items.size() + CreativeSections.ROW - 1) / CreativeSections.ROW - VISIBLE_ROWS;
		int first = Math.max((int) (scrollOffs * rows + .5), 0);
		var font = Minecraft.getInstance().font;
		for (int i = 0; i < CreativeSections.SECTIONS.size(); i++) {
			int row = CreativeSections.bannerRow(i) - first;
			if (CreativeSections.bannerRow(i) < 0 || row < 0 || row >= VISIBLE_ROWS)
				continue;
			CreativeSections.Section section = CreativeSections.SECTIONS.get(i);
			int x = 8, y = 17 + row * HEIGHT;
			graphics.blit(section.banner(), x, y, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
			// a box to fit the name, its corners cut, and the name outlined in it
			int w = font.width(section.title());
			graphics.fill(x + 2, y + 3, x + w + 10, y + 15, PLATE);
			graphics.fill(x + 2, y + 2, x + w + 10, y + 3, PLATE_EDGE);
			graphics.fill(x + 2, y + 15, x + w + 10, y + 16, PLATE_EDGE);
			graphics.fill(x + 1, y + 3, x + 2, y + 15, PLATE_EDGE);
			graphics.fill(x + w + 10, y + 3, x + w + 11, y + 15, PLATE_EDGE);
			for (int[] d : new int[][] { { -1, 0 }, { 1, 0 }, { 0, -1 }, { 0, 1 } })
				graphics.drawString(font, section.title(), x + 6 + d[0], y + 5 + d[1], TITLE_OUTLINE, false);
			graphics.drawString(font, section.title(), x + 6, y + 5, TITLE, false);
		}
	}

}
