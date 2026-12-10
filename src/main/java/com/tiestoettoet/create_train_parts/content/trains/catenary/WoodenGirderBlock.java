package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.util.function.Predicate;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.decoration.girder.GirderBlock;
import com.simibubi.create.content.decoration.girder.GirderPlacementHelper;

import net.createmod.catnip.placement.IPlacementHelper;
import net.createmod.catnip.placement.PlacementHelpers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A girder made of wood and andesite. Joins up, extends with the placement
 * helper and takes the wrench like Create's metal girder, and carries catenary
 * connectors the same way. There is no shaft-encased version, so putting a
 * shaft in it does nothing.
 */
public class WoodenGirderBlock extends GirderBlock {

	private static final int PLACEMENT_HELPER = PlacementHelpers.register(new PlacementHelper());

	public WoodenGirderBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
		Player player, InteractionHand hand, BlockHitResult hitResult) {
		// the metal girder's version would turn this into a metal girder with a shaft,
		// and its wrench and placement helper only know the metal girder
		if (player == null || AllBlocks.SHAFT.isIn(stack))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

		if (AllItems.WRENCH.isIn(stack) && !player.isShiftKeyDown()) {
			if (WoodenGirderWrenchBehavior.handleClick(level, pos, state, hitResult))
				return ItemInteractionResult.sidedSuccess(level.isClientSide);
			return ItemInteractionResult.FAIL;
		}

		IPlacementHelper helper = PlacementHelpers.get(PLACEMENT_HELPER);
		if (helper.matchesItem(stack))
			return helper.getOffset(player, level, state, pos, hitResult)
				.placeInWorld(level, (BlockItem) stack.getItem(), player, hand, hitResult);

		return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}

	/** Create's girder placement helper, for wooden girders placed onto wooden girders. */
	private static class PlacementHelper extends GirderPlacementHelper {

		@Override
		public Predicate<ItemStack> getItemPredicate() {
			return CatenaryFeature.WOODEN_GIRDER::isIn;
		}

		@Override
		public Predicate<BlockState> getStatePredicate() {
			return CatenaryFeature.WOODEN_GIRDER::has;
		}

	}

}
