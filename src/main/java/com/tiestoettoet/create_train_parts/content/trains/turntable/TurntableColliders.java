package com.tiestoettoet.create_train_parts.content.trains.turntable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Gives the blocks a track turntable carries, lifted out of the world, what
 * entities collide with: a box about each part of each block as it is
 * turned. Blocks turned an eighth get the box around them, a little larger.
 */
public final class TurntableColliders {

	private static final Set<TrackTurntableBlockEntity> CLIENT = ConcurrentHashMap.newKeySet();
	private static final Set<TrackTurntableBlockEntity> SERVER = ConcurrentHashMap.newKeySet();

	private TurntableColliders() {}

	static void add(TrackTurntableBlockEntity turntable) {
		side(turntable.getLevel()).add(turntable);
	}

	static void remove(TrackTurntableBlockEntity turntable) {
		side(turntable.getLevel()).remove(turntable);
	}

	private static Set<TrackTurntableBlockEntity> side(Level level) {
		return level != null && level.isClientSide ? CLIENT : SERVER;
	}

	/** The entity collisions, with those of the carried blocks within reach of the box added. */
	public static List<VoxelShape> addTo(List<VoxelShape> shapes, Entity entity, AABB reach) {
		Level level = entity.level();
		Set<TrackTurntableBlockEntity> tables = side(level);
		if (tables.isEmpty())
			return shapes;
		List<VoxelShape> all = null;
		for (TrackTurntableBlockEntity turntable : tables) {
			if (turntable.getLevel() != level || turntable.isRemoved() || turntable.carried().isEmpty())
				continue;
			for (AABB box : turntable.collisionBoxes()) {
				if (!box.intersects(reach))
					continue;
				if (all == null)
					all = new ArrayList<>(shapes);
				all.add(Shapes.create(box));
			}
		}
		return all == null ? shapes : all;
	}

	/**
	 * The boxes of carried blocks turned this far about the pivot, leaving
	 * out those standing in the world.
	 */
	static List<AABB> boxes(TrackTurntableBlockEntity turntable, float angle) {
		List<AABB> boxes = new ArrayList<>();
		BlockPos center = turntable.trackCenter();
		Vec3 pivot = Vec3.atBottomCenterOf(center);
		for (TrackTurntableBlockEntity.Piece piece : turntable.carried()) {
			if (turntable.standingPieces().contains(piece.offset()))
				continue;
			VoxelShape shape = piece.state().getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
			if (shape.isEmpty())
				continue;
			BlockPos from = center.offset(piece.offset());
			for (AABB part : shape.toAabbs()) {
				AABB placed = part.move(from);
				double minX = Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
				for (double x : new double[] { placed.minX, placed.maxX })
					for (double z : new double[] { placed.minZ, placed.maxZ }) {
						Vec3 corner = TurntableHolds.rotate(new Vec3(x, 0, z), pivot, angle);
						minX = Math.min(minX, corner.x);
						minZ = Math.min(minZ, corner.z);
						maxX = Math.max(maxX, corner.x);
						maxZ = Math.max(maxZ, corner.z);
					}
				boxes.add(new AABB(minX, placed.minY, minZ, maxX, placed.maxY, maxZ));
			}
		}
		return boxes;
	}

}
