package com.tiestoettoet.create_train_parts.content.trains.accumulator;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import com.tiestoettoet.create_train_parts.content.trains.catenary.ElectricTrain;

import net.minecraft.client.renderer.MultiBufferSource;

/**
 * When the train is taken apart, each accumulator gets back an even share of
 * the train's energy. On the move, its bar shows the train's charge.
 */
public class TrainAccumulatorMovementBehaviour implements MovementBehaviour {

	@Override
	public void stopMoving(MovementContext context) {
		if (context.world.isClientSide || context.blockEntityData == null)
			return;
		if (!(context.contraption.entity instanceof CarriageContraptionEntity entity) || entity.getCarriage() == null)
			return;
		TrainBattery battery = ((ElectricTrain) entity.getCarriage().train).createTrainParts$battery();
		context.blockEntityData.putInt("Energy", battery.share());
	}

	@Override
	public void renderInContraption(MovementContext context, VirtualRenderWorld renderWorld, ContraptionMatrices matrices,
		MultiBufferSource buffer) {
		TrainAccumulatorRenderer.renderInContraption(context, matrices, buffer);
	}

}
