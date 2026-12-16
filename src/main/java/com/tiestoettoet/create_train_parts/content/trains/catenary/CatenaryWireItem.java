package com.tiestoettoet.create_train_parts.content.trains.catenary;

import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.tiestoettoet.create_train_parts.compat.createaddition.CreateAdditionCompat;
import net.minecraft.world.phys.Vec3;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Catenary Wire hangs contact wire between two connectors, however they are
 * placed. Power Cable links any two of them, generators included, with a plain
 * cable that carries power but that trains can't draw from. Click one end, then
 * the other; sneak-click anything to start over.
 */
public class CatenaryWireItem extends Item {

	private static final String FIRST = "CatenaryFirstEnd";

	private final boolean cable;

	public CatenaryWireItem(Properties properties, boolean cable) {
		super(properties);
		this.cable = cable;
	}

	public static CatenaryWireItem catenary(Properties properties) {
		return new CatenaryWireItem(properties, false);
	}

	public static CatenaryWireItem cable(Properties properties) {
		return new CatenaryWireItem(properties, true);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Player player = context.getPlayer();
		ItemStack stack = context.getItemInHand();
		if (player == null)
			return InteractionResult.PASS;

		if (player.isShiftKeyDown()) {
			if (firstEnd(stack) == null)
				return InteractionResult.PASS;
			if (!level.isClientSide) {
				stack.removeTagKey(FIRST);
				player.displayClientMessage(Component.translatable("create_train_parts.catenary.cleared"), true);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}

		// one of our connectors or generators, or another mod's wire node, like a Crafts & Additions connector
		boolean ours = BlockEntityBehaviour.get(level, pos, CatenaryNodeBehaviour.TYPE) != null;
		if (!ours && !CreateAdditionCompat.isForeignNode(level, pos))
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		if (!ours) {
			Vec3 attach = CreateAdditionCompat.foreignAttach(level, pos);
			if (attach == null || !CatenaryNetwork.get((ServerLevel) level).putForeignNode(pos, attach))
				return InteractionResult.FAIL;
		}

		BlockPos first = firstEnd(stack);
		if (first == null) {
			stack.getOrCreateTag().putLong(FIRST, pos.asLong());
			player.displayClientMessage(Component.translatable("create_train_parts.catenary.first"
				+ (cable ? "_cable" : "")), true);
			level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, .5f, 1.2f);
			return InteractionResult.SUCCESS;
		}

		CatenaryNetwork.LinkResult result = CatenaryNetwork.get((ServerLevel) level).link(first, pos, cable);
		if (result != CatenaryNetwork.LinkResult.OK) {
			player.displayClientMessage(Component.translatable("create_train_parts.catenary."
				+ result.name().toLowerCase(), (int) CatenaryNetwork.MAX_LENGTH).withStyle(ChatFormatting.RED), true);
			if (result == CatenaryNetwork.LinkResult.MISSING || result == CatenaryNetwork.LinkResult.ALREADY_LINKED)
				stack.removeTagKey(FIRST);
			return InteractionResult.FAIL;
		}

		stack.removeTagKey(FIRST);
		if (!player.getAbilities().instabuild)
			stack.shrink(1);
		player.displayClientMessage(Component.translatable("create_train_parts.catenary.linked")
			.withStyle(ChatFormatting.GREEN), true);
		level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1, 1);
		return InteractionResult.SUCCESS;
	}

	private static BlockPos firstEnd(ItemStack stack) {
		CompoundTag tag = stack.getTag();
		if (tag == null || !tag.contains(FIRST))
			return null;
		return BlockPos.of(tag.getLong(FIRST));
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return firstEnd(stack) != null;
	}

}
