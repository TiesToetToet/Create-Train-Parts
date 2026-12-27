package com.tiestoettoet.create_train_parts.content.decoration.slidingDoor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.neoforge.network.PacketDistributor;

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
		PacketDistributor.sendToServer(new BothHalvesPacket(now));
	}

}
