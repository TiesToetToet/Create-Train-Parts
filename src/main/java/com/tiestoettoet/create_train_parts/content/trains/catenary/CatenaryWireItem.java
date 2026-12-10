package com.tiestoettoet.create_train_parts.content.trains.catenary;

import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Links two connectors with contact wire, or a generator to a connector with a
 * feeder: click one end, then the other. Sneak-click anything to start over.
 */
public class CatenaryWireItem extends Item {

	private static final String FIRST = "CatenaryFirstEnd";

	public CatenaryWireItem(Properties properties) {
		super(properties);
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
				stack.remove(DataComponents.CUSTOM_DATA);
				player.displayClientMessage(Component.translatable("create_train_parts.catenary.cleared"), true);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}

		if (BlockEntityBehaviour.get(level, pos, CatenaryNodeBehaviour.TYPE) == null)
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;

		BlockPos first = firstEnd(stack);
		if (first == null) {
			CompoundTag tag = new CompoundTag();
			tag.putLong(FIRST, pos.asLong());
			stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
			player.displayClientMessage(Component.translatable("create_train_parts.catenary.first"), true);
			level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, .5f, 1.2f);
			return InteractionResult.SUCCESS;
		}

		CatenaryNetwork.LinkResult result = CatenaryNetwork.get((ServerLevel) level).link(first, pos);
		if (result != CatenaryNetwork.LinkResult.OK) {
			player.displayClientMessage(Component.translatable("create_train_parts.catenary."
				+ result.name().toLowerCase(), (int) CatenaryNetwork.MAX_LENGTH).withStyle(ChatFormatting.RED), true);
			if (result == CatenaryNetwork.LinkResult.MISSING || result == CatenaryNetwork.LinkResult.ALREADY_LINKED)
				stack.remove(DataComponents.CUSTOM_DATA);
			return InteractionResult.FAIL;
		}

		stack.remove(DataComponents.CUSTOM_DATA);
		if (!player.getAbilities().instabuild)
			stack.shrink(1);
		player.displayClientMessage(Component.translatable("create_train_parts.catenary.linked")
			.withStyle(ChatFormatting.GREEN), true);
		level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1, 1);
		return InteractionResult.SUCCESS;
	}

	private static BlockPos firstEnd(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null || !data.contains(FIRST))
			return null;
		return BlockPos.of(data.copyTag().getLong(FIRST));
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return firstEnd(stack) != null;
	}

}
