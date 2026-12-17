package com.tiestoettoet.create_train_parts.compat;

import java.util.Set;

import com.tiestoettoet.create_train_parts.content.trains.catenary.PantographBlock;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

/** Pantographs that can run one of our electric trains: ours, and those of other catenary mods. */
public class ForeignPantographs {

	private static final Set<ResourceLocation> OTHERS = Set.of(
		ResourceLocation.fromNamespaceAndPath("electroenergetics", "pantograph"),
		ResourceLocation.fromNamespaceAndPath("moderntrainparts", "pantograph"),
		ResourceLocation.fromNamespaceAndPath("pantographsandwires", "pantograph"));

	public static boolean isPantograph(BlockState state) {
		return state.getBlock() instanceof PantographBlock
			|| !state.isAir() && OTHERS.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
	}

}
