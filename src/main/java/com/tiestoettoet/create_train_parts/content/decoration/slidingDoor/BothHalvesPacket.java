package com.tiestoettoet.create_train_parts.content.decoration.slidingDoor;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.tiestoettoet.create_train_parts.CreateTrainParts;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Tells the server whether a player holds Control, which makes a click on a
 * copycat door act on both of its halves. The server never sees the keys
 * otherwise, so the client sends this whenever it changes, see
 * {@link CopycatDoorKeys}.
 */
public record BothHalvesPacket(boolean held) implements CustomPacketPayload {

	public static final Type<BothHalvesPacket> TYPE = new Type<>(CreateTrainParts.asResource("copycat_door_both_halves"));
	public static final StreamCodec<ByteBuf, BothHalvesPacket> STREAM_CODEC =
		ByteBufCodecs.BOOL.map(BothHalvesPacket::new, BothHalvesPacket::held);

	private static final Set<UUID> HOLDING = ConcurrentHashMap.newKeySet();

	@Override
	public Type<BothHalvesPacket> type() {
		return TYPE;
	}

	public static void handle(BothHalvesPacket packet, IPayloadContext context) {
		UUID id = context.player().getUUID();
		if (packet.held)
			HOLDING.add(id);
		else
			HOLDING.remove(id);
	}

	/** Whether the player's clicks on a copycat door go to both halves. */
	public static boolean bothHalves(Player player) {
		return HOLDING.contains(player.getUUID());
	}

}
