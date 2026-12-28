package com.tiestoettoet.create_train_parts.content.trains.turntable;

import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;
import com.simibubi.create.foundation.gui.AllIcons;

/** Where a track turntable may stop: every quarter turn, or every eighth, onto diagonal track. */
public enum TurntableStops implements INamedIconOptions {

	QUARTER(AllIcons.I_TOOL_ROTATE),
	EIGHTH(AllIcons.I_FOLLOW_DIAGONAL);

	private final AllIcons icon;

	TurntableStops(AllIcons icon) {
		this.icon = icon;
	}

	@Override
	public AllIcons getIcon() {
		return icon;
	}

	@Override
	public String getTranslationKey() {
		return "create_train_parts.track_turntable.stops." + name().toLowerCase(java.util.Locale.ROOT);
	}

}
