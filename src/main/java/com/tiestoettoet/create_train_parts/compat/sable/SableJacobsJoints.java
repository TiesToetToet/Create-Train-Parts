package com.tiestoettoet.create_train_parts.compat.sable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import org.joml.Quaterniond;
import org.joml.Vector3d;

import com.simibubi.create.content.trains.bogey.AbstractBogeyBlock;
import com.tiestoettoet.create_train_parts.CreateTrainParts;
import com.tiestoettoet.create_train_parts.content.trains.bogey.JacobsBogey;
import com.tiestoettoet.create_train_parts.content.trains.bogey.JacobsBogeyBlock;

import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.physics.constraint.ConstraintJointAxis;
import dev.ryanhcode.sable.api.physics.constraint.GenericConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.constraint.GenericConstraintHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Holds Jacobs bogies together on Sable trains, such as those of Loconautics.
 * There every carriage is a sub-level of its own that only stays with the next
 * one through something joining the two, and the two halves of a Jacobs bogie
 * are just bogeys. When two sub-levels each carry a half facing the other,
 * this puts a ball joint between them where the bogie's pivot is, so the
 * carriages turn around it but can no longer pull apart.
 * <p>
 * Joints only last as long as the physics world, so they are found again
 * after a reload, from where the halves are then.
 */
public final class SableJacobsJoints {

	/** Bogeys further apart than this belong to carriages that are not joined. */
	private static final double MAX_DISTANCE = JacobsBogey.MAX_GAP + 1.5;
	/** How closely both bogeys have to line up with the line between them. */
	private static final double MIN_ALIGNMENT = .9;
	private static final int SCAN_INTERVAL = 10;

	private record Half(ServerSubLevel subLevel, BlockPos pos, Vec3 world, Vec3 axis) {
	}

	/**
	 * A joint between two sub-levels, through the halves at these positions
	 * in each.
	 */
	private record Joint(GenericConstraintHandle handle, ServerSubLevel first, BlockPos firstPos,
		ServerSubLevel second, BlockPos secondPos) {

		boolean involves(UUID subLevel) {
			return first.getUniqueId().equals(subLevel) || second.getUniqueId().equals(subLevel);
		}

		UUID other(UUID subLevel) {
			return first.getUniqueId().equals(subLevel) ? second.getUniqueId() : first.getUniqueId();
		}
	}

	private static final Set<Joint> JOINTS = ConcurrentHashMap.newKeySet();

	private SableJacobsJoints() {
	}

	public static void register() {
		NeoForge.EVENT_BUS.addListener(SableJacobsJoints::onLevelTick);
		NeoForge.EVENT_BUS.addListener(SableJacobsJoints::onServerStopped);
	}

	/**
	 * Every sub-level joined to this one through a Jacobs bogie.
	 */
	public static void collectJoined(UUID subLevel, Consumer<UUID> joined) {
		for (Joint joint : JOINTS)
			if (joint.involves(subLevel))
				joined.accept(joint.other(subLevel));
	}

	private static void onServerStopped(ServerStoppedEvent event) {
		JOINTS.clear();
	}

	private static void onLevelTick(LevelTickEvent.Post event) {
		if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % SCAN_INTERVAL != 0)
			return;
		ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
		if (container == null)
			return;

		releaseBroken(level);
		List<Half> halves = findHalves(container);
		if (halves.size() < 2)
			return;

		Set<BlockPos> joined = new HashSet<>();
		for (Joint joint : JOINTS) {
			if (joint.first().getLevel() != level)
				continue;
			joined.add(joint.firstPos());
			joined.add(joint.secondPos());
		}

		for (int i = 0; i < halves.size(); i++) {
			Half first = halves.get(i);
			if (joined.contains(first.pos()))
				continue;
			Half partner = closestPartner(first, halves, joined);
			if (partner == null || closestPartner(partner, halves, joined) != first)
				continue;
			if (join(container, first, partner)) {
				joined.add(first.pos());
				joined.add(partner.pos());
			}
		}
	}

	private static void releaseBroken(ServerLevel level) {
		JOINTS.removeIf(joint -> {
			if (joint.first().getLevel() != level)
				return false;
			boolean broken = !joint.handle().isValid() || joint.first().isRemoved() || joint.second().isRemoved()
				|| !isHalf(level.getBlockState(joint.firstPos())) || !isHalf(level.getBlockState(joint.secondPos()));
			if (broken && joint.handle().isValid())
				joint.handle().remove();
			return broken;
		});
	}

	private static List<Half> findHalves(ServerSubLevelContainer container) {
		List<Half> halves = new ArrayList<>();
		for (ServerSubLevel subLevel : container.getAllSubLevels()) {
			if (subLevel.isRemoved())
				continue;
			Pose3dc pose = subLevel.logicalPose();
			for (PlotChunkHolder holder : subLevel.getPlot().getLoadedChunks()) {
				if (holder.getChunk() == null)
					continue;
				for (BlockEntity be : holder.getChunk().getBlockEntities().values()) {
					BlockState state = be.getBlockState();
					if (!isHalf(state))
						continue;
					BlockPos pos = be.getBlockPos();
					Direction along = Direction.get(Direction.AxisDirection.POSITIVE, state.getValue(AbstractBogeyBlock.AXIS));
					halves.add(new Half(subLevel, pos, pose.transformPosition(Vec3.atCenterOf(pos)),
						pose.transformNormal(Vec3.atLowerCornerOf(along.getNormal())).normalize()));
				}
			}
		}
		return halves;
	}

	private static boolean isHalf(BlockState state) {
		return state.getBlock() instanceof JacobsBogeyBlock;
	}

	/**
	 * The nearest half on another sub-level that lines up with this one, or
	 * null if there is none close enough.
	 */
	private static Half closestPartner(Half half, List<Half> halves, Set<BlockPos> joined) {
		Half closest = null;
		double closestDistance = MAX_DISTANCE;
		for (Half other : halves) {
			if (other.subLevel() == half.subLevel() || joined.contains(other.pos()))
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
	 * Puts a ball joint between the two halves' sub-levels, halfway between
	 * the halves, which is where the shared bogie turns.
	 */
	private static boolean join(ServerSubLevelContainer container, Half first, Half second) {
		ServerSubLevel a = first.subLevel();
		ServerSubLevel b = second.subLevel();
		if (a.getMassTracker().isInvalid() || b.getMassTracker().isInvalid())
			return false;

		Vec3 pivot = first.world().add(second.world()).scale(.5);
		Vec3 inA = a.logicalPose().transformPositionInverse(pivot);
		Vec3 inB = b.logicalPose().transformPositionInverse(pivot);
		GenericConstraintConfiguration config = new GenericConstraintConfiguration(
			new Vector3d(inA.x, inA.y, inA.z), new Vector3d(inB.x, inB.y, inB.z),
			new Quaterniond(), new Quaterniond(),
			EnumSet.of(ConstraintJointAxis.LINEAR_X, ConstraintJointAxis.LINEAR_Y, ConstraintJointAxis.LINEAR_Z));

		PhysicsPipeline pipeline = container.physicsSystem().getPipeline();
		GenericConstraintHandle handle = pipeline.addConstraint(a, b, config);
		if (handle == null)
			return false;
		// The carriages are a block or two apart and may brush on curves
		handle.setContactsEnabled(false);
		pipeline.wakeUp(a);
		pipeline.wakeUp(b);
		JOINTS.add(new Joint(handle, a, first.pos(), b, second.pos()));
		CreateTrainParts.LOGGER.debug("Joined Sable sub-levels {} and {} at a Jacobs bogie", a.getUniqueId(),
			b.getUniqueId());
		return true;
	}

}
