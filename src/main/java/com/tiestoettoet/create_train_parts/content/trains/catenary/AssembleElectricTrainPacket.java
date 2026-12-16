package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.util.function.Supplier;

import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.station.StationEditPacket;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/** The station's "Assemble Electric Train" button: assembles like Create's button, as an electric train. */
public record AssembleElectricTrainPacket(BlockPos pos) {

	public void encode(FriendlyByteBuf buffer) {
		buffer.writeBlockPos(pos);
	}

	public static AssembleElectricTrainPacket decode(FriendlyByteBuf buffer) {
		return new AssembleElectricTrainPacket(buffer.readBlockPos());
	}

	public static void handle(AssembleElectricTrainPacket packet, Supplier<NetworkEvent.Context> supplier) {
		NetworkEvent.Context context = supplier.get();
		context.enqueueWork(() -> {
			ServerPlayer player = context.getSender();
			if (player != null && player.level().getBlockEntity(packet.pos) instanceof StationBlockEntity station)
				((ElectricStation) station).createTrainParts$requestElectric();
		});
		// Create's own handler checks the player and the station, then assembles, queued after the request above.
		// The packet goes through a buffer as if sent, as only reading it back fills in its settings.
		FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
		StationEditPacket.tryAssemble(packet.pos).write(buffer);
		new StationEditPacket(buffer).handle(context);
		context.setPacketHandled(true);
	}

}
