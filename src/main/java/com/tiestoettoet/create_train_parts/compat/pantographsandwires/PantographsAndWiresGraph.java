package com.tiestoettoet.create_train_parts.compat.pantographsandwires;

import java.util.Collection;

import org.joml.Vector3d;

import de.mrjulsen.wires.WiresApi;
import de.mrjulsen.wires.graph.NewWireCollision;
import de.mrjulsen.wires.graph.WireGraphManager;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Looks through the catenary wires of Create: Pantographs & Wires. Only loaded when it is installed. */
final class PantographsAndWiresGraph {

	private PantographsAndWiresGraph() {}

	static double wireRise(Level level, Vec3 point, double reach, double maxRise) {
		int minX = Mth.floor(point.x - reach), maxX = Mth.floor(point.x + reach);
		int minZ = Mth.floor(point.z - reach), maxZ = Mth.floor(point.z + reach);
		int minY = Mth.floor(point.y), maxY = Mth.floor(point.y + maxRise);
		double lowest = Double.NaN;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int y = minY; y <= maxY; y++)
			for (int x = minX; x <= maxX; x++)
				for (int z = minZ; z <= maxZ; z++) {
					pos.set(x, y, z);
					for (NewWireCollision wire : collisionsIn(level, pos))
						for (NewWireCollision.WireBlockCollision piece : wire.collisionsInBlock(pos)) {
							double rise = riseAbove(piece.getAbsoluteInVector(), piece.getAbsoluteOutVector(), point, reach);
							if (rise > 0 && rise <= maxRise && (Double.isNaN(lowest) || rise < lowest))
								lowest = rise;
						}
				}
		return lowest;
	}

	private static Collection<NewWireCollision> collisionsIn(Level level, BlockPos pos) {
		BlockPos at = pos.immutable();
		return level.isClientSide
			? WireGraphManager.getClient(level, WiresApi.PAW_CATENARY_WIRES).getCollisionsInBlock(at)
			: WireGraphManager.get(level, WiresApi.PAW_CATENARY_WIRES).getCollisionsInBlock(at);
	}

	/**
	 * How far above the point this straight piece of wire passes, where it
	 * comes closest to the point seen from above, or NaN if it never comes
	 * within reach sideways.
	 */
	private static double riseAbove(Vector3d a, Vector3d b, Vec3 point, double reach) {
		double dx = b.x - a.x, dz = b.z - a.z;
		double lengthSqr = dx * dx + dz * dz;
		double t = lengthSqr < 1e-9 ? 0 : Mth.clamp(((point.x - a.x) * dx + (point.z - a.z) * dz) / lengthSqr, 0, 1);
		double x = a.x + dx * t, z = a.z + dz * t;
		if ((x - point.x) * (x - point.x) + (z - point.z) * (z - point.z) > reach * reach)
			return Double.NaN;
		return a.y + (b.y - a.y) * t - point.y;
	}

}
