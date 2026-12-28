package com.tiestoettoet.create_train_parts.compat.sable;

import com.tiestoettoet.create_train_parts.compat.loconautics.LoconauticsJacobsCoupling;

import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * Sable, and the train mods built on it, when they are installed. Nothing here
 * touches their classes; they are only loaded once they are known to be there.
 * Without Sable the companion library alone answers for it.
 */
public final class SableCompat {

	public static final String SABLE = "sable";
	public static final String LOCONAUTICS = "loconautics";

	private SableCompat() {
	}

	public static void init() {
		ModList mods = ModList.get();
		if (!mods.isLoaded(SABLE))
			return;
		SableJacobsJoints.register();
		SableTurntableRide.register();
		if (FMLEnvironment.dist.isClient())
			SableJacobsFrames.register();
		if (mods.isLoaded(LOCONAUTICS))
			LoconauticsJacobsCoupling.register();
	}
}
