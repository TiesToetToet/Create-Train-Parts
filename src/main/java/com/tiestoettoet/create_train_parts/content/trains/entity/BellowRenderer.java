package com.tiestoettoet.create_train_parts.content.trains.entity;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.tiestoettoet.create_train_parts.AllPartialModels;
import com.tiestoettoet.create_train_parts.foundation.collision.BellowCollisionGeometry;
import com.tiestoettoet.create_train_parts.foundation.collision.BellowSegment;
import com.tiestoettoet.create_train_parts.foundation.collision.BellowSize;

import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class BellowRenderer {

    /**
     * Draws this carriage's share of the bellows: the first half of the
     * connection to the carriage behind it and the second half of the one from
     * the carriage in front. Drawing them while the carriage itself is drawn
     * puts them in the entity pass, which shader packs render, and splitting
     * each connection keeps every half with a carriage that is on screen.
     */
    public static void renderForCarriage(CarriageContraptionEntity entity, float partialTicks, PoseStack ms,
            MultiBufferSource buffer, int light) {
        Carriage carriage = entity.getCarriage();
        if (carriage == null || carriage.train == null)
            return;

        // The pose stack sits where the carriage is drawn this frame
        Vec3 origin = new Vec3(Mth.lerp(partialTicks, entity.xOld, entity.getX()),
                Mth.lerp(partialTicks, entity.yOld, entity.getY()),
                Mth.lerp(partialTicks, entity.zOld, entity.getZ()));
        VertexConsumer vb = buffer.getBuffer(RenderType.solid());

        List<BellowSegment> behind = BellowCollisionGeometry.buildSegments(entity, partialTicks);
        renderSegments(behind.subList(0, half(behind)), origin, light, ms, vb);

        List<Carriage> carriages = carriage.train.carriages;
        int index = carriages.indexOf(carriage);
        if (index <= 0)
            return;
        // Not getDimensional, which adds this dimension to the carriage ahead
        // and so keeps it from going through a portal, see BellowCollisionGeometry.
        Carriage.DimensionalCarriageEntity previousDimensional = carriages.get(index - 1)
                .getDimensionalIfPresent(entity.level().dimension());
        CarriageContraptionEntity previous = previousDimensional == null ? null : previousDimensional.entity.get();
        if (previous == null)
            return;
        List<BellowSegment> ahead = BellowCollisionGeometry.buildSegments(previous, partialTicks);
        renderSegments(ahead.subList(half(ahead), ahead.size()), origin, light, ms, vb);
    }

    private static int half(List<BellowSegment> segments) {
        return (segments.size() + 1) / 2;
    }

    /**
     * Draws a prepared bellow curve. Positions are absolute, so pass the origin
     * the pose stack is currently centred on, or {@link Vec3#ZERO} when it is
     * already in world space.
     */
    public static void renderSegments(List<BellowSegment> segments, Vec3 origin, int light, PoseStack ms,
            VertexConsumer vb) {
        BlockState air = Blocks.AIR.defaultBlockState();

        for (BellowSegment segment : segments) {
            Vec3 tangent = segment.tangent();
            Vec3 curvePosition = segment.center();
            BellowSize segmentSize = segment.size();
            float segmentStretch = (float) (segment.length() / BellowSize.MODEL_DEPTH);

            float segmentYRot = AngleHelper.deg(Mth.atan2(tangent.z, tangent.x)) - 90;
            float segmentXRot = AngleHelper
                    .deg(Math.atan2(tangent.y, Math.sqrt(tangent.x * tangent.x + tangent.z * tangent.z)));

            ms.pushPose();
            ms.translate(
                    curvePosition.x - origin.x,
                    curvePosition.y - origin.y,
                    curvePosition.z - origin.z);

            // The model runs along +Z, which a positive X rotation tips
            // downwards, so climbing segments need the negated pitch.
            CachedBuffers.partial(AllPartialModels.BELLOW_CABLE, air)
                    .rotateYDegrees(-segmentYRot)
                    .rotateXDegrees(-segmentXRot)
                    .scale(segmentSize.widthScale(), segmentSize.heightScale(), segmentStretch)
                    .translate(0, segmentSize.localVerticalOffset(), 0)
                    .light(light)
                    .renderInto(ms, vb);

            ms.popPose();
        }
    }
}
