package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.tiestoettoet.create_train_parts.CreateTrainParts;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/**
 * Takes a wire down with Create's wrench: click a connector, then a connector
 * or generator it is wired to, and the wire or Power Cable between them comes
 * down, back into the player's inventory. Clicking the first connector again,
 * or something it isn't wired to, lets go of it.
 */
@Mod.EventBusSubscriber(modid = CreateTrainParts.MOD_ID)
public final class CatenaryWrench {

	/** The connector each player clicked first: kept apart for the client and the server, which share this in singleplayer. */
	private static final Map<UUID, GlobalPos> CLIENT = new HashMap<>(), SERVER = new HashMap<>();

	private CatenaryWrench() {}

	@SubscribeEvent
	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		Player player = event.getEntity();
		Level level = event.getLevel();
		BlockPos pos = event.getPos();
		if (player.isShiftKeyDown() || !AllItems.WRENCH.isIn(event.getItemStack()))
			return;
		CatenaryNodeBehaviour node = BlockEntityBehaviour.get(level, pos, CatenaryNodeBehaviour.TYPE);
		if (node == null)
			return;
		Map<UUID, GlobalPos> picked = level.isClientSide ? CLIENT : SERVER;
		UUID id = player.getUUID();
		GlobalPos first = picked.get(id);
		if (first != null && !first.dimension().equals(level.dimension())) {
			picked.remove(id);
			first = null;
		}
		if (first == null) {
			// a generator is only ever the second end; otherwise the wrench turns it as usual
			if (!(level.getBlockState(pos).getBlock() instanceof CatenaryConnectorBlock))
				return;
			picked.put(id, GlobalPos.of(level.dimension(), pos.immutable()));
			message(player, level, Component.translatable("create_train_parts.catenary.wrench_first"));
			handled(event, level);
			return;
		}

		BlockPos firstPos = first.pos();
		if (firstPos.equals(pos)) {
			picked.remove(id);
			message(player, level, Component.translatable("create_train_parts.catenary.wrench_cleared"));
			handled(event, level);
			return;
		}

		picked.remove(id);
		handled(event, level);
		if (!(level instanceof ServerLevel server))
			return;
		CatenaryNetwork.Removed removed = CatenaryNetwork.get(server).unlink(firstPos, pos);
		if (removed.catenary() + removed.cables() == 0) {
			message(player, level, Component.translatable("create_train_parts.catenary.not_linked")
				.withStyle(ChatFormatting.RED));
			return;
		}
		removed.give(player);
		message(player, level, Component.translatable("create_train_parts.catenary.unlinked")
			.withStyle(ChatFormatting.GREEN));
		level.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 1, 1);
	}

	private static void message(Player player, Level level, Component message) {
		if (!level.isClientSide)
			player.displayClientMessage(message, true);
	}

	private static void handled(PlayerInteractEvent.RightClickBlock event, Level level) {
		event.setCanceled(true);
		event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
	}

}
