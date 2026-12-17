package com.tiestoettoet.create_train_parts.compat.sable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

import com.simibubi.create.content.trains.bogey.AbstractBogeyBlock;
import net.createmod.catnip.animation.AnimationTickHolder;
import com.simibubi.create.content.trains.bogey.AbstractBogeyBlockEntity;
import com.tiestoettoet.create_train_parts.content.trains.bogey.JacobsBogey;
import com.tiestoettoet.create_train_parts.content.trains.bogey.JacobsBogeyBlock;

import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Draws the shared frame of a Jacobs bogie on Sable trains, such as those of
 * Loconautics. There the two halves are bogey blocks on two carriages that are
 * each a sub-level of their own, not bogeys of one Create train, so they are
 * paired up here, much like {@link SableJacobsJoints} does to hold the
 * carriages together, and told where the frame between them goes.
 */
public final class SableJacobsFrames {

	private static final double MAX_DISTANCE = JacobsBogey.MAX_GAP + 1.5;
	private static final double MIN_ALIGNMENT = .9;

	/** The halves given a frame last tick, to take it away again once they part. */
	private static final Set<AbstractBogeyBlockEntity> PAIRED = Collections.newSetFromMap(new WeakHashMap<>());

	private record Half(AbstractBogeyBlockEntity be, ClientSubLevel subLevel, Vec3 world, Vec3 axis) {
	}

	/** Two halves sharing a frame, and which of them draws it. */
	private record Pair(Half first, Half second, boolean firstDraws, boolean wide) {
	}

	/** The pairs found this tick, placed again every frame. */
	private static List<Pair> pairs = List.of();

	private SableJacobsFrames() {
	}

	static void register() {
		NeoForge.EVENT_BUS.addListener(SableJacobsFrames::onClientTick);
		NeoForge.EVENT_BUS.addListener(SableJacobsFrames::onRenderFrame);
	}

	private static void onClientTick(ClientTickEvent.Post event) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			PAIRED.clear();
			pairs = List.of();
			return;
		}
		ClientSubLevelContainer container = SubLevelContainer.getContainer(level);
		List<Half> halves = container == null ? List.of() : findHalves(container);

		Set<AbstractBogeyBlockEntity> paired = Collections.newSetFromMap(new IdentityHashMap<>());
		List<Pair> found = new ArrayList<>();
		for (Half half : halves) {
			if (paired.contains(half.be()))
				continue;
			Half partner = closestPartner(half, halves, paired);
			if (partner == null || closestPartner(partner, halves, paired) != half)
				continue;
			int gap = (int) Math.round(half.world().distanceTo(partner.world())) - 1;
			boolean wide = gap >= JacobsBogey.MAX_GAP;
			// one half draws the frame, the same one every tick
			boolean firstDraws = half.subLevel().getUniqueId().compareTo(partner.subLevel().getUniqueId()) < 0;
			found.add(new Pair(half, partner, firstDraws, wide));
			paired.add(half.be());
			paired.add(partner.be());
		}

		for (AbstractBogeyBlockEntity be : PAIRED)
			if (!paired.contains(be))
				JacobsBogey.clear(be.getBogeyData());
		PAIRED.clear();
		PAIRED.addAll(paired);
		pairs = found;
		place(AnimationTickHolder.getPartialTicks());
	}

	/**
	 * Places the frames where the carriages are drawn this frame. Sable draws
	 * each carriage between its ticks, and the client may hear of two
	 * carriages' moves at different times, so placing the frame once a tick
	 * would leave it a little off the carriages at speed, jumping each tick.
	 */
	private static void onRenderFrame(RenderFrameEvent.Pre event) {
		if (!pairs.isEmpty())
			place(AnimationTickHolder.getPartialTicks());
	}

	private static void place(float partialTicks) {
		for (Pair pair : pairs) {
			if (pair.first().be().isRemoved() || pair.second().be().isRemoved())
				continue;
			Vec3 first = pair.first().subLevel().renderPose(partialTicks)
				.transformPosition(Vec3.atCenterOf(pair.first().be().getBlockPos()));
			Vec3 second = pair.second().subLevel().renderPose(partialTicks)
				.transformPosition(Vec3.atCenterOf(pair.second().be().getBlockPos()));
			write(pair.first(), second, pair.firstDraws(), pair.wide(), partialTicks);
			write(pair.second(), first, !pair.firstDraws(), pair.wide(), partialTicks);
		}
	}

	private static List<Half> findHalves(ClientSubLevelContainer container) {
		List<Half> halves = new ArrayList<>();
		for (ClientSubLevel subLevel : container.getAllSubLevels()) {
			if (subLevel.isRemoved())
				continue;
			Pose3dc pose = subLevel.logicalPose();
			for (PlotChunkHolder holder : subLevel.getPlot().getLoadedChunks()) {
				if (holder.getChunk() == null)
					continue;
				for (BlockEntity be : holder.getChunk().getBlockEntities().values()) {
					if (!(be instanceof AbstractBogeyBlockEntity bogey)
						|| !(be.getBlockState().getBlock() instanceof JacobsBogeyBlock))
						continue;
					halves.add(new Half(bogey, subLevel, pose.transformPosition(Vec3.atCenterOf(be.getBlockPos())),
						pose.transformNormal(length(bogey)).normalize()));
				}
			}
		}
		return halves;
	}

	/** Which way the bogey's model runs, as Create turns a placed bogey: along z, or turned onto x. */
	private static Vec3 length(AbstractBogeyBlockEntity be) {
		return be.getBlockState().getValue(AbstractBogeyBlock.AXIS) == Direction.Axis.X
			? new Vec3(1, 0, 0)
			: new Vec3(0, 0, 1);
	}

	/** Its side, as the model's x ends up after that turn. */
	private static Vec3 across(AbstractBogeyBlockEntity be) {
		return be.getBlockState().getValue(AbstractBogeyBlock.AXIS) == Direction.Axis.X
			? new Vec3(0, 0, -1)
			: new Vec3(1, 0, 0);
	}

	private static Half closestPartner(Half half, List<Half> halves, Set<AbstractBogeyBlockEntity> paired) {
		Half closest = null;
		double closestDistance = MAX_DISTANCE;
		for (Half other : halves) {
			if (other.subLevel() == half.subLevel() || paired.contains(other.be()))
				continue;
			Vec3 between = other.world().subtract(half.world());
			double distance = between.length();
			if (distance > closestDistance || distance < 1e-3)
				continue;
			Vec3 direction = between.scale(1 / distance);
			if (Math.abs(direction.dot(half.axis())) < MIN_ALIGNMENT
				|| Math.abs(direction.dot(other.axis())) < MIN_ALIGNMENT)
				continue;
			closest = other;
			closestDistance = distance;
		}
		return closest;
	}

	/**
	 * Tells one half where the frame goes, in its own carriage's frame, as
	 * drawn this frame. The frame is already where it should be, so it isn't
	 * moved on from where it was the tick before.
	 */
	private static void write(Half half, Vec3 partnerWorld, boolean drawFrame, boolean wide, float partialTicks) {
		Vec3 own = Vec3.atCenterOf(half.be().getBlockPos());
		Vec3 other = half.subLevel().renderPose(partialTicks).transformPositionInverse(partnerWorld);
		Vec3 toPair = other.subtract(own);
		JacobsBogey.Placement placement = JacobsBogey.placement(length(half.be()), across(half.be()),
			toPair.scale(.5), toPair);
		JacobsBogey.write(half.be().getBogeyData(), new JacobsBogey.Half(placement, placement, drawFrame, wide));
	}

}
