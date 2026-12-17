package com.tiestoettoet.create_train_parts.content.decoration.slidingHatch;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;

import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Animates hatches on moving contraptions. Unlike the windows they never open
 * by themselves at a station, only when someone opens them.
 */
public class SlidingHatchMovementBehaviour implements MovementBehaviour {

	static class AnimationData {
		final LerpedFloat animation = LerpedFloat.linear();
	}

	@Override
	public boolean mustTickWhileDisabled() {
		return true;
	}

	@Override
	public void tick(MovementContext context) {
		StructureBlockInfo info = context.contraption.getBlocks()
			.get(context.localPos);
		if (info == null)
			return;
		boolean open = SlidingHatchBlockEntity.isOpen(info.state());

		if (!(context.temporaryData instanceof AnimationData))
			context.temporaryData = new AnimationData();
		AnimationData data = (AnimationData) context.temporaryData;

		boolean wasSettled = data.animation.settled();
		data.animation.chase(open ? 1 : 0, .15f, LerpedFloat.Chaser.LINEAR);
		data.animation.tickChaser();
		if (!wasSettled && data.animation.settled() && !open)
			context.world.playLocalSound(context.position.x, context.position.y, context.position.z,
				SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, .125f, 1, false);
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderInContraption(MovementContext context, VirtualRenderWorld renderWorld,
		ContraptionMatrices matrices, MultiBufferSource buffer) {
		SlidingHatchRenderer.renderInContraption(context, renderWorld, matrices, buffer);
	}
}
