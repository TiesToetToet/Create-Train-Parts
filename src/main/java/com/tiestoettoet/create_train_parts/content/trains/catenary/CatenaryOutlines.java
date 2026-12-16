package com.tiestoettoet.create_train_parts.content.trains.catenary;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tiestoettoet.create_train_parts.CreateTrainParts;

import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.createmod.catnip.math.AngleHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.RenderHighlightEvent;

/**
 * Outlines for the catenary blocks that follow their models, tilted parts
 * included. The pantograph's outline includes its folded arms.
 */
@Mod.EventBusSubscriber(Dist.CLIENT)
public class CatenaryOutlines {

	private static final ResourceLocation CONNECTOR = CreateTrainParts.asResource("block/catenary/connector");
	private static final ResourceLocation WOODEN_CONNECTOR = CreateTrainParts.asResource("block/catenary/wooden_connector");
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
			// the blockstate turns the model a quarter for girders along Z
			if (state.getValue(CatenaryConnectorBlock.AXIS) == Axis.Z)
				turn(ms, -90);
			ModelOutline.render(CatenaryFeature.WOODEN_CATENARY_CONNECTOR.has(state) ? WOODEN_CONNECTOR : CONNECTOR, ms, vb);
		} else if (generator) {
			turn(ms, AngleHelper.horizontalAngle(state.getValue(CatenaryGeneratorBlock.HORIZONTAL_FACING)) + 180);
			ModelOutline.render(GENERATOR, ms, vb);
		} else {
			float yRot = Pantograph.yRot(state);
			ms.pushPose();
			turn(ms, yRot);
			ModelOutline.render(Pantograph.isWooden(state) ? WOODEN_PANTOGRAPH_BASE : PANTOGRAPH_BASE, ms, vb);
			ms.popPose();
			Pantograph.render(yRot, Pantograph.FOLDED, Pantograph.isWooden(state), (partial, transform) -> {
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
