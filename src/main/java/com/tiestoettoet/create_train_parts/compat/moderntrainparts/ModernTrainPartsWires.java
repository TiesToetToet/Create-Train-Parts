package com.tiestoettoet.create_train_parts.compat.moderntrainparts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/**
 * The wires of Modern Train Parts, when it is installed. They are blocks,
 * which its pantographs touch from below, and need no power: a train touching
 * one simply runs on it. Our pantographs run under them the same way. They are
 * found by its block tag, so nothing of that mod is loaded.
 */
public final class ModernTrainPartsWires {

	public static final String MOD_ID = "moderntrainparts";
	private static final TagKey<Block> WIRES = TagKey.create(Registries.BLOCK,
		ResourceLocation.fromNamespaceAndPath(MOD_ID, "transfers_electricity_trains"));
	private static Boolean loaded;

	private ModernTrainPartsWires() {}

	public static boolean isLoaded() {
		if (loaded == null)
			loaded = ModList.get() != null && ModList.get().isLoaded(MOD_ID);
		return loaded;
	}

	/**
	 * How far above the point the lowest Modern Train Parts wire within reach
	 * is, NaN if there is none. Its pantographs touch the bottom of a wire
	 * block, so that is where ours do too.
	 */
	public static double wireRise(Level level, Vec3 point, double reach, double maxRise) {
		if (!isLoaded() || level == null)
			return Double.NaN;
		int minX = Mth.floor(point.x - reach), maxX = Mth.floor(point.x + reach);
		int minZ = Mth.floor(point.z - reach), maxZ = Mth.floor(point.z + reach);
		int minY = Mth.floor(point.y) + 1, maxY = Mth.floor(point.y + maxRise);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int y = minY; y <= maxY; y++)
			for (int x = minX; x <= maxX; x++)
				for (int z = minZ; z <= maxZ; z++)
					if (level.getBlockState(pos.set(x, y, z)).is(WIRES)) {
						double rise = y - point.y;
						return rise <= maxRise ? rise : Double.NaN;
					}
		return Double.NaN;
	}

}
