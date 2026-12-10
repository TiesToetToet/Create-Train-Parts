package com.tiestoettoet.create_train_parts.content.trains.catenary;

import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.station.StationEditPacket;
import com.tiestoettoet.create_train_parts.CreateTrainParts;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The station's "Assemble Electric Train" button: assembles like Create's button, as an electric train. */
public record AssembleElectricTrainPacket(BlockPos pos) implements CustomPacketPayload {

	public static final Type<AssembleElectricTrainPacket> TYPE =
		new Type<>(CreateTrainParts.asResource("assemble_electric_train"));
	public static final StreamCodec<ByteBuf, AssembleElectricTrainPacket> STREAM_CODEC =
		BlockPos.STREAM_CODEC.map(AssembleElectricTrainPacket::new, AssembleElectricTrainPacket::pos);

	@Override
	public Type<AssembleElectricTrainPacket> type() {
		return TYPE;
	}

	public static void handle(AssembleElectricTrainPacket packet, IPayloadContext context) {
		if (!(context.player() instanceof ServerPlayer player))
			return;
		if (!(player.level().getBlockEntity(packet.pos) instanceof StationBlockEntity station))
			return;
		((ElectricStation) station).createTrainParts$requestElectric();
		// Create's own handler checks the player and the station, then assembles
		StationEditPacket.tryAssemble(packet.pos).handle(player);
	}

}
