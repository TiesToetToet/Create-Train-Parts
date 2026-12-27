package com.tiestoettoet.create_train_parts.content.decoration.slidingDoor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import com.tiestoettoet.create_train_parts.foundation.network.CTPPackets;

/** Keeps the server told whether Control is held, see {@link BothHalvesPacket}. */
public final class CopycatDoorKeys {

	private static boolean held;

	private CopycatDoorKeys() {}

	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.getConnection() == null)
			return;
		boolean now = Screen.hasControlDown();
		if (now == held)
			return;
		held = now;
		CTPPackets.CHANNEL.sendToServer(new BothHalvesPacket(now));
	}

}
