package com.tiestoettoet.create_train_parts;

import com.simibubi.create.AllBogeyStyles;
import com.simibubi.create.content.trains.bogey.BogeySizes;
import com.simibubi.create.content.trains.bogey.BogeySizes.BogeySize;
import com.tiestoettoet.create_train_parts.foundation.mixin.BogeyStyleAccessor;

public class AllBogeySizes {

	/**
	 * Half of a Jacobs bogie, see
	 * {@link com.tiestoettoet.create_train_parts.content.trains.bogey.JacobsBogey}. Sizes cycle by
	 * wheel radius, so this one sorts after Create's large bogey; the radius is
	 * not used for anything else.
	 */
	public static final BogeySize JACOBS = new BogeySize(CreateTrainParts.asResource("jacobs"), 13 / 16f);

	static {
		BogeySizes.register(JACOBS);
	}

	/**
	 * Makes the Jacobs bogey one of the standard style's sizes, so clicking the
	 * track next to a bogey at a station cycles small, large and Jacobs.
	 */
	public static void register() {
		((BogeyStyleAccessor) AllBogeyStyles.STANDARD).createTrainParts$getSizes()
			.put(JACOBS, AllBlocks.JACOBS_BOGEY);
	}
}
