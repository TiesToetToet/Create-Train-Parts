package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import dev.ryanhcode.sable.companion.SableCompanion;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The wire connectors loaded on the client, so pantographs can find the wire to reach for. */
public class ClientCatenary {

	private static final Set<CatenaryNodeBehaviour> NODES = Collections.newSetFromMap(new WeakHashMap<>());

	static void add(CatenaryNodeBehaviour node) {
		NODES.add(node);
	}

	static void remove(CatenaryNodeBehaviour node) {
		NODES.remove(node);
	}

	/**
	 * The same, in the world the player is in. Blocks drawn on a moving
	 * contraption sit in a stand-in world of their own, where no wires are,
	 * and blocks on a Sable sub-level far off in its plot, so the point is
	 * first brought out to where it is in the world.
	 */
	public static double liveWireRise(Vec3 point, double reach, double maxRise) {
		Level level = Minecraft.getInstance().level;
		return level == null ? Double.NaN
			: liveWireRise(level, SableCompanion.INSTANCE.projectOutOfSubLevel(level, point), reach, maxRise);
	}

	/** Like {@link CatenaryNetwork#liveWireRise}, from what the client knows. */
	public static double liveWireRise(Level level, Vec3 point, double reach, double maxRise) {
		double lowest = Double.NaN;
		for (CatenaryNodeBehaviour node : NODES) {
			if (node.isGenerator() || !node.isLive() || node.getWorld() != level)
				continue;
			if (node.getAttachPoint().distanceToSqr(point) > (CatenaryNetwork.MAX_LENGTH + 4) * (CatenaryNetwork.MAX_LENGTH + 4))
				continue;
			for (Wire wire : node.ownWires()) {
				if (wire.feeder())
					continue;
				double rise = wire.riseAbove(point, reach, maxRise);
				if (!Double.isNaN(rise) && (Double.isNaN(lowest) || rise < lowest))
					lowest = rise;
			}
		}
		return lowest;
	}

}
