package com.tiestoettoet.create_train_parts.compat.pantographsandwires;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;

/**
 * Create: Pantographs & Wires, when it is installed. Its wires carry no power
 * and its pantographs power nothing, so a train of ours under its catenary
 * just runs, as under Modern Train Parts' wires. Nothing here touches its
 * classes; they are only loaded, through {@link PantographsAndWiresGraph},
 * once it is known to be there.
 */
public final class PantographsAndWiresCompat {

	public static final String MOD_ID = "pantographsandwires";
	private static Boolean loaded;

	private PantographsAndWiresCompat() {}

	public static boolean isLoaded() {
		if (loaded == null)
			loaded = ModList.get() != null && ModList.get().isLoaded(MOD_ID);
		return loaded;
	}

	/** How far above the point its lowest catenary wire within reach is, NaN if there is none. */
	public static double wireRise(Level level, Vec3 point, double reach, double maxRise) {
		if (!isLoaded() || level == null)
			return Double.NaN;
		try {
			return PantographsAndWiresGraph.wireRise(level, point, reach, maxRise);
		} catch (LinkageError e) {
			// a version of it whose wires work differently: run as if it weren't there
			loaded = false;
			return Double.NaN;
		}
	}

}
