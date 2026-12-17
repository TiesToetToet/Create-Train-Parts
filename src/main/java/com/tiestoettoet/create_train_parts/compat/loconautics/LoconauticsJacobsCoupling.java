package com.tiestoettoet.create_train_parts.compat.loconautics;

import java.util.UUID;
import java.util.function.Consumer;

import com.lycoris.loconautics.trainphysics.TrainConsist;
import com.lycoris.loconautics.trainphysics.coupling.CouplingProvider;
import com.tiestoettoet.create_train_parts.compat.sable.SableJacobsJoints;

import net.minecraft.server.level.ServerLevel;

/**
 * Tells Loconautics that carriages joined through a Jacobs bogie are coupled,
 * so it runs them as one train, like carriages joined by its own couplers.
 */
public final class LoconauticsJacobsCoupling implements CouplingProvider {

	private LoconauticsJacobsCoupling() {
	}

	public static void register() {
		TrainConsist.registerProvider(new LoconauticsJacobsCoupling());
	}

	@Override
	public void collectCoupledSubLevels(ServerLevel level, UUID subLevel, Consumer<UUID> neighbours) {
		SableJacobsJoints.collectJoined(subLevel, neighbours);
	}
}
