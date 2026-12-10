package com.tiestoettoet.create_train_parts.content.trains.catenary;

import net.minecraft.world.phys.Vec3;

/**
 * A stretch of wire between two attach points, drawn and tested with the same
 * shape. A feeder is one sagging cable. Between connectors it is a catenary:
 * a sagging messenger wire on top, a straight contact wire below it and
 * droppers between the two.
 */
public record Wire(Vec3 from, Vec3 to, boolean feeder) {

	/** The messenger sags at most to the bottom of the connector block. */
	public static final double MAX_SAG = CatenaryConnectorBlock.WIRE_HEIGHT;
	/** How far the contact wire hangs below the attach points, just under the connector block. */
	public static final double CONTACT_DROP = MAX_SAG + 1 / 16d;
	/** Roughly how far apart the droppers are, in blocks. */
	public static final double DROPPER_SPACING = 1.5;

	/** How far the middle of the wire (the messenger, for a catenary) sags. */
	public double sag() {
		double length = from.distanceTo(to);
		return feeder ? length * .06 : Math.min(length * .04, MAX_SAG);
	}

	/** A point on the straight contact wire. */
	public Vec3 contactAt(double t) {
		return from.lerp(to, t).subtract(0, CONTACT_DROP, 0);
	}

	/** Where the droppers hang, as fractions along the wire. */
	public double[] dropperPositions() {
		int count = Math.max(1, (int) Math.round(from.distanceTo(to) / DROPPER_SPACING));
		double[] positions = new double[count];
		for (int i = 0; i < count; i++)
			positions[i] = (i + 1) / (double) (count + 1);
		return positions;
	}

	public Vec3 at(double t) {
		Vec3 point = from.lerp(to, t);
		return point.subtract(0, sag() * 4 * t * (1 - t), 0);
	}

	/**
	 * How far above the given point this wire passes, if it passes within
	 * {@code reach} sideways of it and no more than {@code maxRise} above it.
	 * Returns NaN otherwise.
	 */
	public double riseAbove(Vec3 point, double reach, double maxRise) {
		double dx = to.x - from.x;
		double dz = to.z - from.z;
		double lengthSqr = dx * dx + dz * dz;
		double t = lengthSqr < 1e-6 ? 0
			: Math.max(0, Math.min(1, ((point.x - from.x) * dx + (point.z - from.z) * dz) / lengthSqr));
		Vec3 onWire = feeder ? at(t) : contactAt(t);
		double sideX = onWire.x - point.x;
		double sideZ = onWire.z - point.z;
		if (sideX * sideX + sideZ * sideZ > reach * reach)
			return Double.NaN;
		double rise = onWire.y - point.y;
		return rise > 0 && rise <= maxRise ? rise : Double.NaN;
	}

	/** The lowest rise of any of these wires above the point, NaN if none is in reach. */
	public static double lowestRise(Iterable<Wire> wires, Vec3 point, double reach, double maxRise) {
		double lowest = Double.NaN;
		for (Wire wire : wires) {
			double rise = wire.riseAbove(point, reach, maxRise);
			if (!Double.isNaN(rise) && (Double.isNaN(lowest) || rise < lowest))
				lowest = rise;
		}
		return lowest;
	}

}
