package com.tiestoettoet.create_train_parts.content.decoration.slidingDoor;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;

/**
 * Tells the server whether a player holds Control, which makes a click on a
 * copycat door act on both of its halves. The server never sees the keys
 * otherwise, so the client sends this whenever it changes, see
 * {@link CopycatDoorKeys}.
 */
public record BothHalvesPacket(boolean held) {

	private static final Set<UUID> HOLDING = ConcurrentHashMap.newKeySet();

	public void encode(FriendlyByteBuf buffer) {
		buffer.writeBoolean(held);
	}

	public static BothHalvesPacket decode(FriendlyByteBuf buffer) {
		return new BothHalvesPacket(buffer.readBoolean());
	}

	public static void handle(BothHalvesPacket packet, Supplier<NetworkEvent.Context> supplier) {
		NetworkEvent.Context context = supplier.get();
		ServerPlayer player = context.getSender();
		if (player != null) {
			if (packet.held)
				HOLDING.add(player.getUUID());
			else
				HOLDING.remove(player.getUUID());
		}
		context.setPacketHandled(true);
	}

	/** Whether the player's clicks on a copycat door go to both halves. */
	public static boolean bothHalves(Player player) {
		return HOLDING.contains(player.getUUID());
	}

}
