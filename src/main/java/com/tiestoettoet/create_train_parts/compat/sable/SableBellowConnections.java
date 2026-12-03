package com.tiestoettoet.create_train_parts.compat.sable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tiestoettoet.create_train_parts.content.trains.bellow.BellowBlock;
import com.tiestoettoet.create_train_parts.content.trains.bellow.BellowBlockEntity;
import com.tiestoettoet.create_train_parts.content.trains.entity.BellowRenderer;
import com.tiestoettoet.create_train_parts.foundation.collision.BellowCollisionGeometry;
import com.tiestoettoet.create_train_parts.foundation.collision.BellowSize;

import dev.ryanhcode.sable.companion.ClientSubLevelAccess;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Connects bellows on Sable sub-levels, which is how trains from mods like
 * Loconautics exist. Those carriages are not Create contraptions, so the
 * bellows stay real block entities and are paired across sub-levels here.
 * Without Sable installed the companion finds no sub-levels and this does
 * nothing.
 */
public final class SableBellowConnections {

    /**
     * Bellows further apart than this are on unrelated sub-levels, not on
     * neighbouring carriages.
     */
    private static final double MAX_CONNECTION_DISTANCE = 8;

    private static final Set<BellowBlockEntity> LOADED = Collections.newSetFromMap(new WeakHashMap<>());

    private SableBellowConnections() {
    }

    private record PlacedBellow(UUID subLevel, Vec3 position, Vec3 outward, Vec3 up, BellowSize size) {
    }

    public static void onLoad(BellowBlockEntity be) {
        LOADED.add(be);
    }

    public static void onUnload(BellowBlockEntity be) {
        LOADED.remove(be);
    }

    public static void renderAll(PoseStack ms, MultiBufferSource buffer, Vec3 camera, float partialTicks) {
        Level level = Minecraft.getInstance().level;
        if (level == null || LOADED.isEmpty())
            return;

        List<PlacedBellow> bellows = findBellows(level, partialTicks);
        if (bellows.size() < 2)
            return;

        VertexConsumer vb = buffer.getBuffer(RenderType.solid());
        for (int i = 0; i < bellows.size(); i++) {
            PlacedBellow first = bellows.get(i);
            PlacedBellow second = closestPartner(first, bellows);
            if (second == null)
                continue;
            // Both ends find each other, so only one of them draws the curve.
            int j = bellows.indexOf(second);
            if (j < i || closestPartner(second, bellows) != first)
                continue;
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
        for (BellowBlockEntity be : LOADED) {
            if (be.isRemoved() || be.getLevel() != level)
                continue;
            ClientSubLevelAccess subLevel = SableCompanion.INSTANCE.getContainingClient(be);
            if (subLevel == null)
                continue;

            // Matches the pose Sable draws the sub-level with, so the curve
            // stays attached to the frames between ticks.
            Pose3dc pose = subLevel.renderPose(partialTicks);
            Direction facing = be.getBlockState().getValue(BellowBlock.FACING);
            // The frame sits on the face opposite the block's facing.
            Vec3 localOutward = Vec3.atLowerCornerOf(facing.getOpposite().getNormal());

            bellows.add(new PlacedBellow(
                    subLevel.getUniqueId(),
                    pose.transformPosition(Vec3.atCenterOf(be.getBlockPos())),
                    pose.transformNormal(localOutward).normalize(),
                    pose.transformNormal(new Vec3(0, 1, 0)).normalize(),
                    be.getSize()));
        }
        return bellows;
    }

    private static PlacedBellow closestPartner(PlacedBellow bellow, List<PlacedBellow> candidates) {
        PlacedBellow closest = null;
        double closestDistanceSqr = MAX_CONNECTION_DISTANCE * MAX_CONNECTION_DISTANCE;

        for (PlacedBellow candidate : candidates) {
            if (candidate.subLevel().equals(bellow.subLevel()))
                continue;
            if (!candidate.size().equals(bellow.size()))
                continue;
            if (!BellowCollisionGeometry.openTowardsEachOther(bellow.position(), bellow.outward(),
                    candidate.position(), candidate.outward()))
                continue;

            double distanceSqr = bellow.position().distanceToSqr(candidate.position());
            if (distanceSqr >= closestDistanceSqr)
                continue;

            closestDistanceSqr = distanceSqr;
            closest = candidate;
        }
        return closest;
    }
}
