package com.tiestoettoet.create_train_parts.content.trains.bogey;

import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.tiestoettoet.create_train_parts.AllBogeySizes;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Half of a Jacobs bogie. On its own it is a regular small bogey. When the
 * neighbouring carriage's bogey at the same coupling is one as well and the
 * carriages are close enough, both move under the coupling and each shows the
 * wheelset on its own carriage's side, so together they look like one bogie
 * shared by two carriages.
 * <p>
 * Renderers only get to see a bogey's data, so the client writes the pairing
 * into it every tick, see {@code JacobsBogeyConnections}.
 */
public final class JacobsBogey {

	/** Carriages further apart than this keep their own bogeys. */
	public static final int MAX_GAP = 2;

	/** How far the coupling is from the bogey, along its own length. */
	private static final String OFFSET_KEY = "CreateTrainPartsJacobsOffset";
	/** How far the coupling is to the side of the bogey, across its length. */
	private static final String LATERAL_KEY = "CreateTrainPartsJacobsLateral";
	/** How far the line to the paired bogey turns away from this bogey's own heading. */
	private static final String TURN_KEY = "CreateTrainPartsJacobsTurn";
	/** Where the frame was the tick before, to move it smoothly in between. */
	private static final String PREVIOUS_KEY = "CreateTrainPartsJacobsPrevious";
	/** Only one half of a pair draws the shared middle part. */
	private static final String FRAME_KEY = "CreateTrainPartsJacobsFrame";
	/** Carriages two blocks apart get the wider middle part. */
	private static final String WIDE_KEY = "CreateTrainPartsJacobsWide";
	/** Ends of a bogey on its own that are coupled to the next carriage. */
	private static final String COUPLED_AHEAD_KEY = "CreateTrainPartsJacobsCoupledAhead";
	private static final String COUPLED_BEHIND_KEY = "CreateTrainPartsJacobsCoupledBehind";

	private JacobsBogey() {
	}

	/**
	 * Where the shared frame sits, in the bogey's own frame, so it stays
	 * centred between both bogeys and points from one to the other, also on
	 * curves.
	 *
	 * @param offset  distance along the bogey's length to the coupling,
	 *                halfway to the paired bogey
	 * @param lateral distance across the bogey's length to that point
	 * @param turn    degrees the line to the paired bogey turns away from this
	 *                bogey's length
	 */
	public record Placement(float offset, float lateral, float turn) {

		Placement lerp(Placement to, float delta) {
			return new Placement(Mth.lerp(delta, offset, to.offset), Mth.lerp(delta, lateral, to.lateral),
				Mth.lerp(delta, turn, to.turn));
		}

		private CompoundTag write() {
			CompoundTag tag = new CompoundTag();
			tag.putFloat(OFFSET_KEY, offset);
			tag.putFloat(LATERAL_KEY, lateral);
			tag.putFloat(TURN_KEY, turn);
			return tag;
		}

		private static Placement read(CompoundTag tag) {
			return new Placement(tag.getFloat(OFFSET_KEY), tag.getFloat(LATERAL_KEY), tag.getFloat(TURN_KEY));
		}
	}

	/**
	 * How a bogey joined to its neighbour is drawn. Pairs are worked out once
	 * a tick, so the frame is placed between the last two ticks' placements
	 * while drawing, or it would jump along at speed.
	 *
	 * @param placement where the frame is this tick
	 * @param previous  where the frame was the tick before
	 * @param drawFrame whether this half draws the shared frame
	 * @param wide      whether the carriages are two blocks apart instead of one
	 */
	/**
	 * Where the shared frame sits for a bogey whose model runs along
	 * {@code length}, with {@code across} to its side, given the way to the
	 * coupling and to the paired bogey, all in the same frame.
	 */
	public static Placement placement(Vec3 length, Vec3 across, Vec3 toCoupling, Vec3 toPair) {
		float turn = (float) Math.toDegrees(Math.atan2(toPair.dot(across), toPair.dot(length)));
		// The frame is modelled along the bogey's length, and the pair may lie
		// on either end, so it only turns by how far the line leaves that axis
		if (turn > 90)
			turn -= 180;
		else if (turn < -90)
			turn += 180;
		return new Placement((float) toCoupling.dot(length), (float) toCoupling.dot(across), turn);
	}

	public record Half(Placement placement, Placement previous, boolean drawFrame, boolean wide) {

		public Placement at(float partialTicks) {
			return previous.lerp(placement, partialTicks);
		}
	}

	/**
	 * Which couplings join into a Jacobs bogie: entry {@code i} is the one
	 * between carriages {@code i} and {@code i + 1}. Both bogeys at a coupling
	 * have to be Jacobs bogeys, at most {@link #MAX_GAP} blocks apart. A carriage
	 * on a single bogey joins the carriage ahead if it can, and then not the one
	 * behind as well.
	 *
	 * @param spacing the train's carriage spacing, bogey to bogey
	 */
	public static boolean[] joinedCouplings(List<Carriage> carriages, List<Integer> spacing) {
		boolean[] joined = new boolean[Math.max(0, carriages.size() - 1)];
		for (int i = 0; i < joined.length; i++) {
			Carriage carriage = carriages.get(i);
			if (!isJacobs(carriage.trailingBogey()) || !isJacobs(carriages.get(i + 1).leadingBogey()))
				continue;
			if (i > 0 && joined[i - 1] && !carriage.isOnTwoBogeys())
				continue;
			// The spacing runs between the two bogeys, which each sit under
			// their carriage's last block, so the gap is one block less
			if (spacing.get(i) - 1 > MAX_GAP)
				continue;
			joined[i] = true;
		}
		return joined;
	}

	/**
	 * The first carriage that stands on a single Jacobs bogey joined to one
	 * neighbour while it has another neighbour on its other end, or -1. A
	 * joined Jacobs bogey draws no coupling, so that other carriage would float
	 * along without anything holding it.
	 */
	public static int carriageWithoutCoupling(List<Carriage> carriages, List<Integer> spacing) {
		boolean[] joined = joinedCouplings(carriages, spacing);
		for (int i = 1; i < carriages.size() - 1; i++) {
			Carriage carriage = carriages.get(i);
			if (!carriage.isOnTwoBogeys() && isJacobs(carriage.leadingBogey()) && (joined[i - 1] || joined[i]))
				return i;
		}
		return -1;
	}

	public static boolean isJacobs(@Nullable CarriageBogey bogey) {
		return bogey != null && bogey.bogeyData != null && bogey.getSize() == AllBogeySizes.JACOBS;
	}

	/**
	 * How the bogey is joined, or null when it stands on its own.
	 */
	@Nullable
	public static Half read(CompoundTag bogeyData) {
		if (!bogeyData.contains(OFFSET_KEY))
			return null;
		Placement placement = Placement.read(bogeyData);
		Placement previous = bogeyData.contains(PREVIOUS_KEY)
			? Placement.read(bogeyData.getCompound(PREVIOUS_KEY))
			: placement;
		return new Half(placement, previous, bogeyData.getBoolean(FRAME_KEY), bogeyData.getBoolean(WIDE_KEY));
	}


	public static void write(CompoundTag bogeyData, Half half) {
		bogeyData.merge(half.placement().write());
		bogeyData.put(PREVIOUS_KEY, half.previous().write());
		bogeyData.putBoolean(FRAME_KEY, half.drawFrame());
		bogeyData.putBoolean(WIDE_KEY, half.wide());
	}


	public static void clear(CompoundTag bogeyData) {
		bogeyData.remove(OFFSET_KEY);
		bogeyData.remove(LATERAL_KEY);
		bogeyData.remove(TURN_KEY);
		bogeyData.remove(PREVIOUS_KEY);
		bogeyData.remove(FRAME_KEY);
		bogeyData.remove(WIDE_KEY);
		bogeyData.remove(COUPLED_AHEAD_KEY);
		bogeyData.remove(COUPLED_BEHIND_KEY);
	}

	/**
	 * Which ends of a bogey on its own hold a coupling: ahead is towards the
	 * carriage in front, which Create puts on the bogey's -z end.
	 */
	public record Couplings(boolean ahead, boolean behind) {
	}

	public static Couplings readCouplings(CompoundTag bogeyData) {
		return new Couplings(bogeyData.getBoolean(COUPLED_AHEAD_KEY), bogeyData.getBoolean(COUPLED_BEHIND_KEY));
	}

	public static void writeCouplings(CompoundTag bogeyData, Couplings couplings) {
		bogeyData.putBoolean(COUPLED_AHEAD_KEY, couplings.ahead());
		bogeyData.putBoolean(COUPLED_BEHIND_KEY, couplings.behind());
	}
}
