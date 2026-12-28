package com.tiestoettoet.create_train_parts.content.trains.turntable;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.AllItems;
import com.simibubi.create.AllSpecialTextures;
import com.simibubi.create.content.equipment.goggles.GogglesItem;

import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Highlights a track turntable's radius, at track level, while it is looked
 * at, or while the player wears goggles within its circle: what is
 * glued to its track within that turns with it.
 */
public final class TurntableRangeDisplay {

	/** How far above or below the turntable the player may be. */
	private static final int REACH = 12;
	/** The largest radius a turntable can be set to. */
	private static final int MAX_RADIUS = TrackTurntableBlockEntity.MAX_RADIUS;

	private TurntableRangeDisplay() {}

	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null)
			return;
		TrackTurntableBlockEntity turntable = lookedAt(mc);
		if (turntable == null && GogglesItem.isWearingGoggles(mc.player))
			turntable = inRange(mc);
		// only while it is set up: inactive
		if (turntable == null || turntable.isActive())
			return;
		ItemStack main = mc.player.getMainHandItem();
		ItemStack off = mc.player.getOffhandItem();
// or by hand:
		ItemStack held = mc.player.getItemInHand(InteractionHand.MAIN_HAND);
		boolean holdingGlue = main.is(AllItems.SUPER_GLUE.get()) || off.is(AllItems.SUPER_GLUE.get());
		if (holdingGlue) {
			return;
		}
		int radius = turntable.getRadius();
		BlockPos center = turntable.trackCenter();
		List<BlockPos> cells = new ArrayList<>();
		for (int dx = -radius; dx <= radius; dx++)
			for (int dz = -radius; dz <= radius; dz++)
				if (TrackTurntableBlockEntity.inRadius(dx, dz, radius))
					cells.add(center.offset(dx, -1, dz));
		Outliner.getInstance()
			.showCluster(turntable, cells)
			.colored(0x9ED2F0)
			.disableLineNormals()
			.lineWidth(1 / 16f)
			.withFaceTexture(AllSpecialTextures.HIGHLIGHT_CHECKERED);
	}

	@Nullable
	private static TrackTurntableBlockEntity lookedAt(Minecraft mc) {
		if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK)
			return null;
		return mc.level.getBlockEntity(hit.getBlockPos()) instanceof TrackTurntableBlockEntity turntable
			? turntable : null;
	}

	/**
	 * The nearest turntable whose circle the player stands in, up to
	 * {@link #REACH} blocks above or below it: on its track, or in its machine room.
	 */
	@Nullable
	private static TrackTurntableBlockEntity inRange(Minecraft mc) {
		BlockPos feet = mc.player.blockPosition();
		int chunks = (MAX_RADIUS >> 4) + 1;
		int cx = feet.getX() >> 4, cz = feet.getZ() >> 4;
		TrackTurntableBlockEntity nearest = null;
		double best = Double.MAX_VALUE;
		for (int x = cx - chunks; x <= cx + chunks; x++)
			for (int z = cz - chunks; z <= cz + chunks; z++) {
				LevelChunk chunk = mc.level.getChunkSource().getChunk(x, z, false);
				if (chunk == null)
					continue;
				for (BlockEntity be : chunk.getBlockEntities().values()) {
					if (!(be instanceof TrackTurntableBlockEntity turntable) || turntable.isActive())
						continue;
					BlockPos center = turntable.trackCenter();
					int dx = feet.getX() - center.getX(), dz = feet.getZ() - center.getZ();
					int dy = feet.getY() - be.getBlockPos().getY();
					if (Math.abs(dy) > REACH || !TrackTurntableBlockEntity.inRadius(dx, dz, turntable.getRadius()))
						continue;
					double distance = feet.distSqr(center);
					if (distance < best) {
						best = distance;
						nearest = turntable;
					}
				}
			}
		return nearest;
	}

}
