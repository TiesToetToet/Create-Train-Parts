package com.tiestoettoet.create_train_parts.compat.sable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tiestoettoet.create_train_parts.compat.sable.SableBellowConnections.PlacedBellow;
import com.tiestoettoet.create_train_parts.content.trains.bellow.BellowBlockEntity;
import com.tiestoettoet.create_train_parts.content.trains.entity.BellowRenderer;
import com.tiestoettoet.create_train_parts.foundation.collision.BellowCollisionGeometry;

import dev.ryanhcode.sable.companion.ClientSubLevelAccess;
import dev.ryanhcode.sable.companion.SableCompanion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the curve between bellows on neighbouring Sable sub-levels, paired
 * the same way as in {@link SableBellowConnections}. Client only.
 */
public final class SableBellowConnectionsClient {

    /** Bellows the client drew a passage from in the last frame. */
    private static final Set<BellowBlockEntity> CONNECTED = Collections.newSetFromMap(new WeakHashMap<>());

    private SableBellowConnectionsClient() {
    }

    public static void renderAll(PoseStack ms, MultiBufferSource buffer, Vec3 camera, float partialTicks) {
        CONNECTED.clear();
        Level level = Minecraft.getInstance().level;
        if (level == null || SableBellowConnections.CLIENT_LOADED.isEmpty())
            return;

        List<PlacedBellow> bellows = findBellows(level, partialTicks);
        if (bellows.size() < 2)
            return;

        VertexConsumer vb = buffer.getBuffer(RenderType.solid());
        for (int i = 0; i < bellows.size(); i++) {
            PlacedBellow first = bellows.get(i);
            PlacedBellow second = SableBellowConnections.closestPartner(first, bellows);
            if (second == null)
                continue;
            // Both ends find each other, so only one of them draws the curve.
            int j = bellows.indexOf(second);
            if (j < i || SableBellowConnections.closestPartner(second, bellows) != first)
                continue;
            CONNECTED.add(first.be());
            CONNECTED.add(second.be());
            if (!first.position().closerThan(camera, 64))
                continue;

            Vec3 middle = first.position().add(second.position()).scale(0.5);
            int light = LevelRenderer.getLightColor(level, BlockPos.containing(middle));
            BellowRenderer.renderSegments(
                    BellowCollisionGeometry.buildSegments(first.position(), first.outward(), first.up(),
                            second.position(), second.outward(), second.up(), first.size()),
                    camera, light, ms, vb);
        }
    }

    private static List<PlacedBellow> findBellows(Level level, float partialTicks) {
        List<PlacedBellow> bellows = new ArrayList<>();
        for (BellowBlockEntity be : SableBellowConnections.CLIENT_LOADED) {
            if (be.isRemoved() || be.getLevel() != level)
                continue;
            ClientSubLevelAccess subLevel = SableCompanion.INSTANCE.getContainingClient(be);
            if (subLevel == null)
                continue;

            // Matches the pose Sable draws the sub-level with, so the curve
            // stays attached to the frames between ticks.
            bellows.add(SableBellowConnections.place(be, subLevel, subLevel.renderPose(partialTicks)));
        }
        return bellows;
    }

    /**
     * Whether the client drew a passage from this bellow, which then needs no
     * arrow to show where to put the other one.
     */
    public static boolean isConnectedOnClient(BellowBlockEntity be) {
        return CONNECTED.contains(be);
    }
}
