package com.tiestoettoet.create_train_parts.content.trains.speedSign;

import org.apache.commons.lang3.mutable.MutableDouble;

import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.Navigation;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.entity.TravellingPoint;
import com.simibubi.create.content.trains.entity.TravellingPoint.IEdgePointListener;

import net.minecraft.network.chat.Component;

/** How trains react to speed signs. Called from TrainMixin and NavigationMixin. */
public class SpeedSigns {

	public static TrainSpeedLimit limitOf(Train train) {
		return ((SpeedLimitedTrain) train).createTrainParts$getSpeedLimit();
	}

	/** Kilo-blocks per hour to Create's blocks per tick: 1000 / 3600 / 20. */
	private static double perTick(int limit) {
		return limit / 72d;
	}

	/**
	 * Wraps the listener Create runs when the front (or back) of a train
	 * passes a point on the track, so it also picks up speed signs.
	 */
	public static IEdgePointListener listen(Train train, IEdgePointListener original, boolean front) {
		return (distance, couple) -> {
			if (!(couple.getFirst() instanceof SpeedSignPoint sign))
				return original.test(distance, couple);
			if (!sign.appliesTowards(couple.getSecond().getSecond()))
				return false;
			TrainSpeedLimit limit = limitOf(train);
			int before = limit.current();
			if (front)
				limit.frontPassed(sign);
			else
				limit.backPassed(sign);
			int after = limit.current();
			if (after != before)
				tellDrivers(train, after);
			return false;
		};
	}

	private static void tellDrivers(Train train, int limit) {
		Component message = limit == 0
			? Component.translatable("create_train_parts.speed_sign.lifted")
			: Component.translatable("create_train_parts.speed_sign.entered", limit);
		for (Carriage carriage : train.carriages)
			carriage.forEachPresentEntity(entity -> entity.getControllingPlayer()
				.map(entity.level()::getPlayerByUUID)
				.ifPresent(player -> player.displayClientMessage(message, true)));
	}

	/** Keeps the speed a train is accelerating to within its current limit. */
	public static void clampTarget(Train train) {
		int limit = limitOf(train).current();
		if (limit == 0)
			return;
		double cap = perTick(limit);
		train.targetSpeed = Math.max(-cap, Math.min(cap, train.targetSpeed));
	}

	/**
	 * Trains on a schedule know their route, so they look ahead and brake in
	 * time to pass a sign at its speed, rather than braking once past it.
	 */
	public static void brakeForSignsAhead(Navigation navigation) {
		Train train = navigation.train;
		if (navigation.destination == null || train.graph == null || train.targetSpeed == 0)
			return;

		TravellingPoint leading = !navigation.destinationBehindTrain ? train.carriages.get(0).getLeadingPoint()
			: train.carriages.get(train.carriages.size() - 1).getTrailingPoint();
		if (leading.edge == null)
			return;

		double acceleration = train.acceleration();
		double fastest = Math.max(Math.abs(train.speed), Math.abs(train.targetSpeed));
		double scanDistance = Math.min(fastest * fastest / (2 * acceleration) + 4, navigation.distanceToDestination);
		if (scanDistance <= 0)
			return;

		TravellingPoint scout = new TravellingPoint(leading.node1, leading.node2, leading.edge, leading.position, false);
		MutableDouble allowed = new MutableDouble(Math.abs(train.targetSpeed));
		double direction = navigation.destinationBehindTrain ? -1 : 1;

		scout.travel(train.graph, scanDistance * direction, navigation.controlSignalScout(), (distance, couple) -> {
			if (distance > scanDistance)
				return true;
			if (couple.getFirst() instanceof SpeedSignPoint sign && sign.getLimit() > 0
				&& sign.appliesTowards(couple.getSecond().getSecond())) {
				double limit = perTick(sign.getLimit());
				// fastest speed from which the train can still slow to the limit by the sign
				double brakeFrom = Math.sqrt(limit * limit + 2 * acceleration * Math.max(0, distance - 1));
				if (brakeFrom < allowed.doubleValue())
					allowed.setValue(brakeFrom);
			}
			return false;
		}, scout.ignoreTurns());

		if (allowed.doubleValue() < Math.abs(train.targetSpeed))
			train.targetSpeed = Math.signum(train.targetSpeed) * allowed.doubleValue();
	}

}
