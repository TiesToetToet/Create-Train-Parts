package com.tiestoettoet.create_train_parts.content.trains.bogey;

import java.util.List;

import com.simibubi.create.CreateClient;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.simibubi.create.content.trains.entity.Train;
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

			// Couplings change, so every pairing is worked out again
			for (Carriage carriage : carriages)
				carriage.bogeys.forEach(bogey -> {
					if (JacobsBogey.isJacobs(bogey))
						JacobsBogey.clear(bogey.bogeyData);
				});

			for (int i = 0; i < carriages.size() - 1; i++) {
				CarriageBogey front = carriages.get(i).trailingBogey();
				CarriageBogey back = carriages.get(i + 1).leadingBogey();
				if (!JacobsBogey.isJacobs(front) || !JacobsBogey.isJacobs(back))
					continue;
				// A carriage on a single bogey could otherwise join on both ends
				if (JacobsBogey.read(front.bogeyData) != null || JacobsBogey.read(back.bogeyData) != null)
					continue;
				// The spacing runs between the two bogeys, which each sit under
				// their carriage's last block, so the gap is one block less
				int gap = train.carriageSpacing.get(i) - 1;
				if (gap > JacobsBogey.MAX_GAP)
					continue;
				join(front, back, gap == JacobsBogey.MAX_GAP);
			}
		}
	}

	private static void join(CarriageBogey front, CarriageBogey back, boolean wide) {
		Vec3 frontPos = front.getAnchorPosition();
		Vec3 backPos = back.getAnchorPosition();
		if (frontPos == null || backPos == null)
			return;

		Vec3 coupling = frontPos.add(backPos).scale(.5);
		JacobsBogey.write(front.bogeyData, new JacobsBogey.Half(along(front, coupling.subtract(frontPos)), true, wide));
		JacobsBogey.write(back.bogeyData, new JacobsBogey.Half(along(back, coupling.subtract(backPos)), false, wide));
	}

	/**
	 * The part of {@code offset} along the bogey's length, which is the axis
	 * its renderer moves it along.
	 */
	private static float along(CarriageBogey bogey, Vec3 offset) {
		float yaw = ((CarriageBogeyAccessor) bogey).createTrainParts$getYaw().getValue();
		Vec3 length = new Vec3(0, 0, 1).yRot(yaw * Mth.DEG_TO_RAD);
		return (float) offset.dot(length);
	}
}
