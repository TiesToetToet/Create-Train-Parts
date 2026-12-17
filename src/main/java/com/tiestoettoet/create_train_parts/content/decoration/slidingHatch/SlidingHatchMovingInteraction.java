package com.tiestoettoet.create_train_parts.content.decoration.slidingHatch;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;

import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.behaviour.SimpleBlockMovingInteraction;
import com.tiestoettoet.create_train_parts.foundation.block.copycat.CopycatMaterialBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

/**
 * Clicking a hatch on a moving contraption opens or closes its whole group,
 * like it does in the world.
 */
public class SlidingHatchMovingInteraction extends SimpleBlockMovingInteraction {

	@Override
	protected BlockState handle(Player player, Contraption contraption, BlockPos pos, BlockState currentState) {
		boolean open = !currentState.getValue(SlidingHatchBlock.OPEN);
		StructureBlockInfo clicked = contraption.getBlocks()
			.get(pos);

		Set<BlockPos> visited = new HashSet<>();
		Queue<BlockPos> frontier = new ArrayDeque<>();
		visited.add(pos);
		frontier.add(pos);
		while (!frontier.isEmpty()) {
			BlockPos current = frontier.poll();
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos next = current.relative(side);
				if (!visited.add(next))
					continue;
				StructureBlockInfo info = contraption.getBlocks()
					.get(next);
				if (info == null || !joins(clicked, info))
					continue;
				frontier.add(next);
				if (info.state().getValue(SlidingHatchBlock.OPEN) != open)
					contraption.entity.setBlock(next, new StructureBlockInfo(info.pos(),
						info.state().setValue(SlidingHatchBlock.OPEN, open), info.nbt()));
			}
		}

		if (player != null && open)
			playSound(player, SoundEvents.IRON_DOOR_OPEN, player.level().random.nextFloat() * 0.1F + 0.9F);
		return currentState.setValue(SlidingHatchBlock.OPEN, open);
	}

	private static boolean joins(StructureBlockInfo clicked, StructureBlockInfo other) {
		return other.state().is(clicked.state().getBlock())
			&& SlidingHatchBlock.sameGroup(clicked.state(), other.state())
			&& Objects.equals(CopycatMaterialBehaviour.readMaterial(clicked.nbt()),
				CopycatMaterialBehaviour.readMaterial(other.nbt()));
	}

	@Override
	protected boolean updateColliders() {
		return true;
	}
}
