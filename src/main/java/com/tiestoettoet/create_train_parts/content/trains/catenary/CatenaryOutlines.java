package com.tiestoettoet.create_train_parts.content.trains.catenary;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tiestoettoet.create_train_parts.CreateTrainParts;

import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.createmod.catnip.math.AngleHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;

/**
 * Outlines for the catenary blocks that follow their models, tilted parts
 * included. The pantograph's outline includes its folded arms.
 */
@EventBusSubscriber(Dist.CLIENT)
public class CatenaryOutlines {

	private static final ResourceLocation WOODEN_PANTOGRAPH_BASE = CreateTrainParts.asResource("block/catenary/wooden_pantograph_base");
	private static final ResourceLocation GENERATOR = CreateTrainParts.asResource("block/catenary/generator");
	private static final ResourceLocation PANTOGRAPH_BASE = CreateTrainParts.asResource("block/catenary/pantograph_base");

	@SubscribeEvent
	public static void onHighlight(RenderHighlightEvent.Block event) {
		Minecraft mc = Minecraft.getInstance();
		BlockPos pos = event.getTarget().getBlockPos();
		BlockState state = mc.level.getBlockState(pos);
		boolean connector = state.getBlock() instanceof CatenaryConnectorBlock;
		boolean generator = state.getBlock() instanceof CatenaryGeneratorBlock;
		boolean pantograph = state.getBlock() instanceof PantographBlock;
		if (!connector && !generator && !pantograph)
			return;

		VertexConsumer vb = event.getMultiBufferSource().getBuffer(RenderType.lines());
		Vec3 cam = event.getCamera().getPosition();
		PoseStack ms = event.getPoseStack();
		ms.pushPose();
		ms.translate(pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z);

		if (connector) {
			// turned as the blockstate turns the model
			int[] rotation = CatenaryConnectorBlock.modelRotation(state);
			TransformStack.of(ms)
				.center()
				.rotateYDegrees(-rotation[1])
				.rotateXDegrees(-rotation[0])
				.uncenter();
			String material = CatenaryFeature.WOODEN_CATENARY_CONNECTOR.has(state) ? "wooden" : "metal";
			ModelOutline.render(CreateTrainParts.asResource("block/connector/" + material
				+ CatenaryConnectorBlock.modelSuffix(state)), ms, vb);
			if (CatenaryConnectorBlock.braced(state))
				ModelOutline.render(CreateTrainParts.asResource("block/connector/" + material + "_brace"), ms, vb);
		} else if (generator) {
			turn(ms, AngleHelper.horizontalAngle(state.getValue(CatenaryGeneratorBlock.HORIZONTAL_FACING)) + 180);
			ModelOutline.render(GENERATOR, ms, vb);
		} else {
			float yRot = Pantograph.yRot(state);
			ms.pushPose();
			turn(ms, yRot);
			ModelOutline.render(Pantograph.isWooden(state) ? WOODEN_PANTOGRAPH_BASE : PANTOGRAPH_BASE, ms, vb);
			ms.popPose();
			// the arms as they are drawn: folded, or raised for show
			float angle = mc.level.getBlockEntity(pos) instanceof PantographBlockEntity be
				? be.getAngle(event.getDeltaTracker().getGameTimeDeltaPartialTick(false))
				: Pantograph.FOLDED;
			Pantograph.render(yRot, angle, Pantograph.isWooden(state), Pantograph.width(state), (partial, transform) -> {
				ms.pushPose();
				transform.accept(TransformStack.of(ms));
				ModelOutline.render(partial.modelLocation(), ms, vb);
				ms.popPose();
			});
		}

		ms.popPose();
		event.setCanceled(true);
	}

	private static void turn(PoseStack ms, float degrees) {
		TransformStack.of(ms)
			.center()
			.rotateYDegrees(degrees)
			.uncenter();
	}

}
