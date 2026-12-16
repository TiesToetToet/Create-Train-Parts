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
 * included.
 */
@Mod.EventBusSubscriber(Dist.CLIENT)
public class CatenaryOutlines {

	private static final ResourceLocation CONNECTOR = CreateTrainParts.asResource("block/catenary/connector");
	private static final ResourceLocation GENERATOR = CreateTrainParts.asResource("block/catenary/generator");

	@SubscribeEvent
	public static void onHighlight(RenderHighlightEvent.Block event) {
		Minecraft mc = Minecraft.getInstance();
		BlockPos pos = event.getTarget().getBlockPos();
		BlockState state = mc.level.getBlockState(pos);
		boolean connector = state.getBlock() instanceof CatenaryConnectorBlock;
		boolean generator = state.getBlock() instanceof CatenaryGeneratorBlock;
		if (!connector && !generator)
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
			ModelOutline.render(CONNECTOR, ms, vb);
		} else {
			turn(ms, AngleHelper.horizontalAngle(state.getValue(CatenaryGeneratorBlock.HORIZONTAL_FACING)) + 180);
			ModelOutline.render(GENERATOR, ms, vb);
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
