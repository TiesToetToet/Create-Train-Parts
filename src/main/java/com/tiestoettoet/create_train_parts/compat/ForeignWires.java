package com.tiestoettoet.create_train_parts.compat;

import com.tiestoettoet.create_train_parts.compat.moderntrainparts.ModernTrainPartsWires;
import com.tiestoettoet.create_train_parts.compat.pantographsandwires.PantographsAndWiresCompat;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Overhead wires of other mods that carry no power of their own, from Modern
 * Train Parts and Create: Pantographs & Wires. A train of ours under one runs
 * like under those mods' own trains: on the wire, without drawing on anything.
 */
public final class ForeignWires {

	private ForeignWires() {}

	/** How far above the point the lowest such wire within reach is, NaN if there is none. */
	public static double rise(Level level, Vec3 point, double reach, double maxRise) {
		double modern = ModernTrainPartsWires.wireRise(level, point, reach, maxRise);
		double paw = PantographsAndWiresCompat.wireRise(level, point, reach, maxRise);
		if (Double.isNaN(modern))
			return paw;
		return Double.isNaN(paw) ? modern : Math.min(modern, paw);
	}

}
