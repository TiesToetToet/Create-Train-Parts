package com.tiestoettoet.create_train_parts.content.trains.bogey;

import javax.annotation.Nullable;

import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.tiestoettoet.create_train_parts.AllBogeySizes;

import net.minecraft.nbt.CompoundTag;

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

	/** How far the bogey moves along its own length to reach the coupling. */
	private static final String OFFSET_KEY = "CreateTrainPartsJacobsOffset";
	/** Only one half of a pair draws the shared frame. */
	private static final String FRAME_KEY = "CreateTrainPartsJacobsFrame";
	/** Carriages two blocks apart get the wider frame. */
	private static final String WIDE_KEY = "CreateTrainPartsJacobsWide";

	private JacobsBogey() {
	}

	/**
	 * How a bogey joined to its neighbour is drawn.
	 *
	 * @param offset    distance to move along the bogey's length, towards the
	 *                  coupling
	 * @param drawFrame whether this half draws the shared frame
	 * @param wide      whether the carriages are two blocks apart instead of one
	 */
	public record Half(float offset, boolean drawFrame, boolean wide) {

		/**
		 * The side, -1 or 1 along the bogey's length, of the wheelset this half
		 * keeps: the one under its own carriage, away from the coupling.
		 */
		public int ownSide() {
			return offset > 0 ? -1 : 1;
		}

		/**
		 * How far the wheelset sits from the coupling. The wheels end up under
		 * the carriage ends: one block out with a one block gap, which is right
		 * where each bogey really is.
		 */
		public float wheelDistance() {
			return wide ? 1.5f : 1;
		}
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
		return new Half(bogeyData.getFloat(OFFSET_KEY), bogeyData.getBoolean(FRAME_KEY),
			bogeyData.getBoolean(WIDE_KEY));
	}

	public static void write(CompoundTag bogeyData, Half half) {
		bogeyData.putFloat(OFFSET_KEY, half.offset());
		bogeyData.putBoolean(FRAME_KEY, half.drawFrame());
		bogeyData.putBoolean(WIDE_KEY, half.wide());
	}

	public static void clear(CompoundTag bogeyData) {
		bogeyData.remove(OFFSET_KEY);
		bogeyData.remove(FRAME_KEY);
		bogeyData.remove(WIDE_KEY);
	}
}
