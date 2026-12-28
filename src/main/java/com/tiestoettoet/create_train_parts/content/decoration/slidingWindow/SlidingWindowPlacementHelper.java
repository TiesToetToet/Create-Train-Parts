package com.tiestoettoet.create_train_parts.content.decoration.slidingWindow;

import java.util.List;
import java.util.function.Predicate;

import com.simibubi.create.content.equipment.extendoGrip.ExtendoGripItem;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.createmod.catnip.placement.IPlacementHelper;
import net.createmod.catnip.placement.PlacementOffset;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Places a sliding window next to the one looked at, holding the same kind:
 * on the side nearest the cursor, in the window's own plane (left, right, up
 * or down), past any windows already in that line, facing the same way.
 */
@MethodsReturnNonnullByDefault
public class SlidingWindowPlacementHelper implements IPlacementHelper {

	@Override
	public Predicate<ItemStack> getItemPredicate() {
		return stack -> stack.getItem() instanceof BlockItem item && item.getBlock() instanceof SlidingWindowBlock;
	}

	@Override
	public Predicate<BlockState> getStatePredicate() {
		return state -> state.getBlock() instanceof SlidingWindowBlock;
	}

	@Override
	public PlacementOffset getOffset(Player player, Level world, BlockState state, BlockPos pos, BlockHitResult ray) {
		ItemStack held = player.getMainHandItem();
		if (!(held.getItem() instanceof BlockItem item) || item.getBlock() != state.getBlock())
			held = player.getOffhandItem();
		if (!(held.getItem() instanceof BlockItem item) || item.getBlock() != state.getBlock())
			return PlacementOffset.fail();

		Direction facing = state.getValue(SlidingWindowBlock.FACING);
		List<Direction> directions = IPlacementHelper.orderedByDistance(pos, ray.getLocation(),
			dir -> dir.getAxis() != facing.getAxis());

		int range = AllConfigs.server().equipment.placementAssistRange.get();
		AttributeInstance reach = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
		if (reach != null && reach.hasModifier(ExtendoGripItem.singleRangeAttributeModifier.id()))
			range += 4;

		for (Direction dir : directions) {
			int windows = 0;
			BlockPos next = pos.relative(dir);
			while (windows < range && sameLine(world.getBlockState(next), state)) {
				windows++;
				next = next.relative(dir);
			}
			if (windows >= range || !world.getBlockState(next).canBeReplaced())
				continue;

			SlidingWindowBlockEntity.SelectionMode mode = state.getValue(SlidingWindowBlock.MODE);
			return PlacementOffset.success(next, placed -> placed
				.setValue(SlidingWindowBlock.FACING, facing)
				.setValue(SlidingWindowBlock.MODE, mode)
				.setValue(SlidingWindowBlock.OPEN, false)
				.setValue(SlidingWindowBlock.POWERED, false)
				.setValue(SlidingWindowBlock.VISIBLE, true));
		}
		return PlacementOffset.fail();
	}

	private static boolean sameLine(BlockState other, BlockState state) {
		return other.getBlock() == state.getBlock()
			&& other.getValue(SlidingWindowBlock.FACING) == state.getValue(SlidingWindowBlock.FACING);
	}
}
