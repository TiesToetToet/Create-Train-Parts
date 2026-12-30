package com.tiestoettoet.create_train_parts.foundation.creative;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

import com.tiestoettoet.create_train_parts.CreateTrainParts;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * The creative tab's groups: each starts on a row of its own, under a row left
 * empty for its banner, and is padded out to whole rows.
 */
public final class CreativeSections {

	public static final int ROW = 9;

	/** A group, its items in parts that each start on a row of their own. */
	public record Section(String id, List<Predicate<String>> parts) {
		Section(String id, Predicate<String> holds) {
			this(id, List.of(holds));
		}

		/** Which of its parts holds the item, by its id, or -1. */
		int partOf(String path) {
			for (int i = 0; i < parts.size(); i++)
				if (parts.get(i).test(path))
					return i;
			return -1;
		}

		public Component title() {
			return Component.translatable("create_train_parts.creative.section." + id);
		}

		public ResourceLocation banner() {
			return CreateTrainParts.asResource("textures/gui/creative/section_" + id + ".png");
		}
	}

	/** In the tab's order: an item goes in the first group that holds it, by its id. */
	public static final List<Section> SECTIONS = List.of(
		new Section("track_and_trackside", p -> p.equals("track_turntable") || p.equals("crossing")
			|| p.equals("arm_extender") || p.equals("pole") || p.equals("sign_pole") || p.startsWith("speed_sign")),
		// everything on a carriage: steps, slides, windows and hatches, then doors and bellows
		new Section("in_and_on_the_train", List.of(
			p -> p.startsWith("train_step_") || p.startsWith("train_slide_")
				|| p.endsWith("_sliding_window") || p.endsWith("_sliding_hatch"),
			p -> p.equals("copycat_door") || p.equals("copycat_folding_door") || p.startsWith("bellow_"))),
		new Section("electrification", p -> p.equals("wooden_girder") || p.contains("catenary")
			|| p.equals("power_cable") || p.endsWith("pantograph") || p.equals("train_accumulator")));

	/** The rows the banners are on, by section, as last laid out; -1 for a section with nothing in it. */
	private static final int[] bannerRows = new int[SECTIONS.size()];

	private CreativeSections() {}

	public static int bannerRow(int section) {
		return bannerRows[section];
	}

	/** The tab's items grouped: a banner row, then each part of the group on rows of its own. */
	public static List<ItemStack> layout(Collection<ItemStack> items) {
		List<List<List<ItemStack>>> grouped = new ArrayList<>();
		for (Section section : SECTIONS) {
			List<List<ItemStack>> parts = new ArrayList<>();
			for (int i = 0; i < section.parts().size(); i++)
				parts.add(new ArrayList<>());
			grouped.add(parts);
		}
		List<ItemStack> rest = new ArrayList<>();
		for (ItemStack stack : items) {
			String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
			boolean placed = false;
			for (int i = 0; i < SECTIONS.size() && !placed; i++) {
				int part = SECTIONS.get(i).partOf(path);
				if (part >= 0) {
					grouped.get(i).get(part).add(stack);
					placed = true;
				}
			}
			if (!placed)
				rest.add(stack);
		}

		List<ItemStack> laidOut = new ArrayList<>();
		for (int i = 0; i < SECTIONS.size(); i++) {
			bannerRows[i] = -1;
			if (grouped.get(i).stream().allMatch(List::isEmpty))
				continue;
			bannerRows[i] = laidOut.size() / ROW;
			pad(laidOut, ROW);
			for (List<ItemStack> part : grouped.get(i)) {
				laidOut.addAll(part);
				pad(laidOut, (laidOut.size() + ROW - 1) / ROW * ROW - laidOut.size());
			}
		}
		// anything in no group last, without a banner
		laidOut.addAll(rest);
		return laidOut;
	}

	private static void pad(List<ItemStack> list, int count) {
		for (int i = 0; i < count; i++)
			list.add(ItemStack.EMPTY);
	}

}
