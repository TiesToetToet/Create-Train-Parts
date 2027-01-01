package com.tiestoettoet.create_train_parts.content.trains.bogey;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.simibubi.create.CreateClient;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import com.tiestoettoet.create_train_parts.content.trains.turntable.TurntableHolds;
import com.tiestoettoet.create_train_parts.foundation.mixin.CarriageBogeyAccessor;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Pairs up Jacobs bogeys at the couplings of client side trains, so their
 * renderers know which half to draw and where.
 */
public final class JacobsBogeyConnections {

	private JacobsBogeyConnections() {
	}

	public static void tick() {
		for (Train train : CreateClient.RAILWAYS.trains.values()) {
			List<Carriage> carriages = train.carriages;

			// Couplings change, so every pairing is worked out again, starting
			// from where each frame was so it can move smoothly from there
			Map<CarriageBogey, JacobsBogey.Half> previous = new IdentityHashMap<>();
			for (int i = 0; i < carriages.size(); i++) {
				Carriage carriage = carriages.get(i);
				boolean coupledAhead = i > 0;
				boolean coupledBehind = i < carriages.size() - 1;
				carriage.bogeys.forEach(bogey -> {
					if (!JacobsBogey.isJacobs(bogey))
						return;
					JacobsBogey.Half half = JacobsBogey.read(bogey.bogeyData);
					if (half != null)
						previous.put(bogey, half);
					JacobsBogey.clear(bogey.bogeyData);
					// A carriage's front bogey holds the coupling ahead and its
					// back bogey the one behind; a lone bogey holds both
					JacobsBogey.writeCouplings(bogey.bogeyData, new JacobsBogey.Couplings(
						coupledAhead && bogey == carriage.leadingBogey(),
						coupledBehind && bogey == carriage.trailingBogey()));
				});
			}

			boolean[] joined = JacobsBogey.joinedCouplings(carriages, train.carriageSpacing);
			for (int i = 0; i < joined.length; i++) {
				if (!joined[i])
					continue;
				CarriageBogey front = carriages.get(i).trailingBogey();
				CarriageBogey back = carriages.get(i + 1).leadingBogey();
				int gap = train.carriageSpacing.get(i) - 1;
				join(front, back, gap == JacobsBogey.MAX_GAP, previous);
			}
		}
	}

	private static void join(CarriageBogey front, CarriageBogey back, boolean wide,
		Map<CarriageBogey, JacobsBogey.Half> previous) {
		Vec3 frontPos = front.getAnchorPosition();
		Vec3 backPos = back.getAnchorPosition();
		if (frontPos == null || backPos == null)
			return;

		Vec3 coupling = frontPos.add(backPos).scale(.5);
		write(front, placement(front, coupling.subtract(frontPos), backPos.subtract(frontPos)), true, wide, previous);
		write(back, placement(back, coupling.subtract(backPos), frontPos.subtract(backPos)), false, wide, previous);
	}

	private static void write(CarriageBogey bogey, JacobsBogey.Placement placement, boolean drawFrame, boolean wide,
		Map<CarriageBogey, JacobsBogey.Half> previous) {
		// A pair that only just joined, or changed shape, starts where it is
		JacobsBogey.Half last = previous.get(bogey);
		JacobsBogey.Placement from = last != null && last.drawFrame() == drawFrame && last.wide() == wide
			? last.placement()
			: placement;
		JacobsBogey.write(bogey.bogeyData, new JacobsBogey.Half(placement, from, drawFrame, wide));
	}

	/**
	 * Expresses where the coupling is, and which way the paired bogey lies, in
	 * the bogey's own frame, the one its renderer draws in.
	 */
	private static JacobsBogey.Placement placement(CarriageBogey bogey, Vec3 toCoupling, Vec3 toPair) {
		// On a turning turntable the bogey is turned with its carriage while the
		// track, and so its anchor, stays where it was: work in the track's frame
		float yaw = (((CarriageBogeyAccessor) bogey).createTrainParts$getYaw().getValue() + turntableTurn(bogey))
			* Mth.DEG_TO_RAD;
		Vec3 length = new Vec3(0, 0, 1).yRot(yaw);
		Vec3 across = new Vec3(1, 0, 0).yRot(yaw);
		float turn = (float) Math.toDegrees(Math.atan2(toPair.dot(across), toPair.dot(length)));
		// The frame is modelled along the bogey's length, and the pair may lie
		// on either end, so it only turns by how far the line leaves that axis
		if (turn > 90)
			turn -= 180;
		else if (turn < -90)
			turn += 180;
		return new JacobsBogey.Placement((float) toCoupling.dot(length), (float) toCoupling.dot(across), turn);
	}

	private static float turntableTurn(CarriageBogey bogey) {
		CarriageContraptionEntity entity = bogey.carriage == null ? null : bogey.carriage.anyAvailableEntity();
		return entity == null ? 0 : TurntableHolds.bogeyTurn(entity);
	}
}
