package com.tiestoettoet.create_train_parts.compat.sable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tiestoettoet.create_train_parts.content.trains.bellow.BellowBlock;
import com.tiestoettoet.create_train_parts.content.trains.bellow.BellowBlockEntity;
import com.tiestoettoet.create_train_parts.content.trains.entity.BellowRenderer;
import com.tiestoettoet.create_train_parts.foundation.collision.BellowCollisionGeometry;
import com.tiestoettoet.create_train_parts.foundation.collision.BellowSize;

import dev.ryanhcode.sable.companion.ClientSubLevelAccess;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.fml.ModList;

/**
 * Connects bellows on Sable sub-levels, which is how trains from mods like
 * Loconautics exist. Those carriages are not Create contraptions, so the
 * bellows stay real block entities and are paired across sub-levels here.
 * The curve is drawn on the client, and each bellow gives entities a floor,
 * walls and roof up to the middle of the passage, see {@link #passageShape}.
 * Without Sable installed the companion finds no sub-levels and this does
 * nothing.
 */
public final class SableBellowConnections {

    /**
     * Bellows further apart than this are on unrelated sub-levels, not on
     * neighbouring carriages.
     */
    private static final double MAX_CONNECTION_DISTANCE = 8;

    /**
     * Where the frame sits in front of the block's centre, the same as the
     * start of the drawn curve, see BellowCollisionGeometry.
     */
    private static final double FRAME_OFFSET = 5 / 16.0;

    /** Thickness of the floor, walls and roof of the passage. */
    private static final double PASSAGE_THICKNESS = 4 / 16.0;

    /**
     * Each half stops short of the middle by this much, so the halves of two
     * carriages never overlap.
     */
    private static final double MIDDLE_GAP = 1 / 32.0;

    // The integrated server ticks on its own thread, so each side keeps its own.
    private static final Set<BellowBlockEntity> CLIENT_LOADED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<BellowBlockEntity> SERVER_LOADED = Collections.newSetFromMap(new WeakHashMap<>());

    private static Boolean sableLoaded;

    /** Bellows the client drew a passage from in the last frame. */
    private static final Set<BellowBlockEntity> CLIENT_CONNECTED = Collections.newSetFromMap(new WeakHashMap<>());

    /** The connected pairs of each level, worked out at most once a tick. */
    private static final Map<Level, Passages> PASSAGES = Collections.synchronizedMap(new WeakHashMap<>());

    /**
     * How far Sable should look past the entity it is colliding right now,
     * see {@link #startEntityCollision}.
     */
    private static final ThreadLocal<Margin> COLLISION_MARGIN = ThreadLocal.withInitial(() -> Margin.NONE);

    /**
     * Blocks to look further sideways, and further down: an entity on the
     * roof of a passage stands well above the bellow at its bottom.
     */
    private record Margin(int sideways, int down) {
        static final Margin NONE = new Margin(0, 0);

        Margin max(Margin other) {
            return new Margin(Math.max(sideways, other.sideways), Math.max(down, other.down));
        }
    }

    private record Passage(Vec3 from, Vec3 to, double radius, Margin margin) {
    }

    private record Passages(long tick, List<Passage> list) {
    }

    private SableBellowConnections() {
    }

    private record PlacedBellow(BellowBlockEntity be, UUID subLevel, Vec3 position, Vec3 outward, Vec3 up,
            BellowSize size) {
    }

    public static void onLoad(BellowBlockEntity be) {
        if (be.getLevel() != null)
            loaded(be.getLevel()).add(be);
    }

    public static void onUnload(BellowBlockEntity be) {
        if (be.getLevel() != null)
            loaded(be.getLevel()).remove(be);
    }

    private static Set<BellowBlockEntity> loaded(Level level) {
        return level.isClientSide ? CLIENT_LOADED : SERVER_LOADED;
    }

    /** Collision shapes are asked for constantly, so skip the work without Sable. */
    public static boolean isActive() {
        if (sableLoaded == null)
            sableLoaded = ModList.get() != null && ModList.get().isLoaded(SableCompat.SABLE);
        return sableLoaded;
    }

    /**
     * The half of the passage to the bellow on the neighbouring carriage that
     * belongs to this bellow, in the block's own coordinates, or null when it
     * is not connected. Sable collides entities with the blocks of a sub-level
     * using their collision shapes, so walking on this half carries the entity
     * along with this carriage, as standing on any other block of it would.
     */
    @Nullable
    public static VoxelShape passageShape(BellowBlockEntity be) {
        Level level = be.getLevel();
        if (level == null || be.isRemoved())
            return null;
        SubLevelAccess subLevel = SableCompanion.INSTANCE.getContaining(level, be.getBlockPos());
        if (subLevel == null)
            return null;

        PlacedBellow self = place(be, subLevel, subLevel.logicalPose());
        List<PlacedBellow> bellows = new ArrayList<>();
        bellows.add(self);
        for (BellowBlockEntity other : loaded(level)) {
            if (other == be || other.isRemoved() || other.getLevel() != level)
                continue;
            SubLevelAccess otherSubLevel = SableCompanion.INSTANCE.getContaining(level, other.getBlockPos());
            if (otherSubLevel == null || otherSubLevel.getUniqueId().equals(subLevel.getUniqueId()))
                continue;
            PlacedBellow placed = place(other, otherSubLevel, otherSubLevel.logicalPose());
            if (placed.position().closerThan(self.position(), MAX_CONNECTION_DISTANCE))
                bellows.add(placed);
        }

        PlacedBellow partner = closestPartner(self, bellows);
        // The same pairing as the drawn curve, so collision matches what is seen.
        if (partner == null || closestPartner(partner, bellows) != self)
            return null;

        Direction facing = be.getBlockState().getValue(BellowBlock.FACING);
        Direction outward = facing.getOpposite();
        Direction side = outward.getClockWise();
        Vec3 partnerLocal = subLevel.logicalPose().transformPositionInverse(partner.position())
                .subtract(Vec3.atCenterOf(be.getBlockPos()));
        double along = partnerLocal.dot(Vec3.atLowerCornerOf(outward.getNormal()));
        double lateral = partnerLocal.dot(Vec3.atLowerCornerOf(side.getNormal()));

        double start = FRAME_OFFSET;
        double end = along / 2 - MIDDLE_GAP;
        if (end <= start)
            return null;

        // The passage leaves straight out of the frame and meets the other half
        // in the middle, shifted halfway to the other frame on curves, so the
        // floor covers both.
        BellowSize size = be.getSize();
        double halfWidth = size.halfWidth();
        double sideMin = Math.min(-halfWidth, lateral / 2 - halfWidth);
        double sideMax = Math.max(halfWidth, lateral / 2 + halfWidth);
        // The drawn floor lies at the bottom of the block whatever the size,
        // see BellowSize#verticalOffset and BellowCollisionGeometry.
        double floor = 0;
        double roof = size.top() - size.bottom();
        double t = PASSAGE_THICKNESS;

        VoxelShape shape = Shapes.empty();
        shape = Shapes.or(shape, box(outward, side, start, end, sideMin - t, sideMax + t, floor - t, floor));
        shape = Shapes.or(shape, box(outward, side, start, end, sideMin - t, sideMax + t, roof, roof + t));
        shape = Shapes.or(shape, box(outward, side, start, end, sideMin - t, sideMin, floor, roof));
        shape = Shapes.or(shape, box(outward, side, start, end, sideMax, sideMax + t, floor, roof));
        return shape;
    }

    /**
     * A box given along the outward and side axes from the block's centre,
     * with heights from the bottom of the block.
     */
    private static VoxelShape box(Direction outward, Direction side, double alongMin, double alongMax,
            double sideMin, double sideMax, double yMin, double yMax) {
        Vec3 o = Vec3.atLowerCornerOf(outward.getNormal());
        Vec3 s = Vec3.atLowerCornerOf(side.getNormal());
        Vec3 a = new Vec3(0.5, 0, 0.5).add(o.scale(alongMin)).add(s.scale(sideMin));
        Vec3 b = new Vec3(0.5, 0, 0.5).add(o.scale(alongMax)).add(s.scale(sideMax));
        return Shapes.box(Math.min(a.x, b.x), yMin, Math.min(a.z, b.z),
                Math.max(a.x, b.x), yMax, Math.max(a.z, b.z));
    }

    private static PlacedBellow place(BellowBlockEntity be, SubLevelAccess subLevel, Pose3dc pose) {
        Direction facing = be.getBlockState().getValue(BellowBlock.FACING);
        // The frame sits on the face opposite the block's facing.
        Vec3 localOutward = Vec3.atLowerCornerOf(facing.getOpposite().getNormal());
        return new PlacedBellow(
                be,
                subLevel.getUniqueId(),
                pose.transformPosition(Vec3.atCenterOf(be.getBlockPos())),
                pose.transformNormal(localOutward).normalize(),
                pose.transformNormal(new Vec3(0, 1, 0)).normalize(),
                be.getSize());
    }

    public static void renderAll(PoseStack ms, MultiBufferSource buffer, Vec3 camera, float partialTicks) {
        CLIENT_CONNECTED.clear();
        Level level = Minecraft.getInstance().level;
        if (level == null || CLIENT_LOADED.isEmpty())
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
            CLIENT_CONNECTED.add(first.be());
            CLIENT_CONNECTED.add(second.be());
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
        for (BellowBlockEntity be : CLIENT_LOADED) {
            if (be.isRemoved() || be.getLevel() != level)
                continue;
            ClientSubLevelAccess subLevel = SableCompanion.INSTANCE.getContainingClient(be);
            if (subLevel == null)
                continue;

            // Matches the pose Sable draws the sub-level with, so the curve
            // stays attached to the frames between ticks.
            bellows.add(place(be, subLevel, subLevel.renderPose(partialTicks)));
        }
        return bellows;
    }

    /**
     * Whether the client drew a passage from this bellow, which then needs no
     * arrow to show where to put the other one.
     */
    public static boolean isConnectedOnClient(BellowBlockEntity be) {
        return CLIENT_CONNECTED.contains(be);
    }

    /**
     * Called as Sable starts colliding an entity with sub-levels. Sable only
     * looks at the blocks of a sub-level that the entity overlaps, and skips
     * air, so an entity in the gap between two carriages never reaches the
     * bellows whose collision shapes hold the passage. For an entity inside a
     * passage Sable is made to look that much further, see
     * {@link #widenCollisionCorner}. Other entities are left alone, since
     * Sable also uses those blocks to decide whether an entity still rides
     * along with a sub-level.
     */
    public static void startEntityCollision(Entity entity) {
        COLLISION_MARGIN.set(isActive() ? marginFor(entity) : Margin.NONE);
    }

    /** A corner of the blocks Sable collides with, moved out by the margin. */
    public static BlockPos widenCollisionCorner(BlockPos corner, boolean max) {
        Margin margin = COLLISION_MARGIN.get();
        if (margin == Margin.NONE)
            return corner;
        int sideways = max ? margin.sideways() : -margin.sideways();
        int down = max ? 0 : -margin.down();
        return new BlockPos(corner.getX() + sideways, corner.getY() + down, corner.getZ() + sideways);
    }

    private static Margin marginFor(Entity entity) {
        Level level = entity.level();
        if (loaded(level).isEmpty())
            return Margin.NONE;
        Passages passages = PASSAGES.get(level);
        if (passages == null || passages.tick() != level.getGameTime()) {
            passages = new Passages(level.getGameTime(), findPassages(level));
            PASSAGES.put(level, passages);
        }
        Vec3 position = entity.getBoundingBox().getCenter();
        Margin margin = Margin.NONE;
        for (Passage passage : passages.list())
            if (distanceToSegment(position, passage.from(), passage.to()) <= passage.radius())
                margin = margin.max(passage.margin());
        return margin;
    }

    private static List<Passage> findPassages(Level level) {
        List<PlacedBellow> bellows = new ArrayList<>();
        for (BellowBlockEntity be : loaded(level)) {
            if (be.isRemoved() || be.getLevel() != level)
                continue;
            SubLevelAccess subLevel = SableCompanion.INSTANCE.getContaining(level, be.getBlockPos());
            if (subLevel != null)
                bellows.add(place(be, subLevel, subLevel.logicalPose()));
        }
        List<Passage> passages = new ArrayList<>();
        for (int i = 0; i < bellows.size(); i++) {
            PlacedBellow first = bellows.get(i);
            PlacedBellow second = closestPartner(first, bellows);
            if (second == null || bellows.indexOf(second) < i || closestPartner(second, bellows) != first)
                continue;
            BellowSize size = first.size();
            double distance = first.position().distanceTo(second.position());
            // Generous: this only decides who Sable looks further for.
            double radius = Math.max(size.width(), size.height()) + 1;
            Margin margin = new Margin((int) Math.ceil(distance / 2) + 1, size.height() + 1);
            passages.add(new Passage(first.position(), second.position(), radius, margin));
        }
        return passages;
    }

    private static double distanceToSegment(Vec3 point, Vec3 from, Vec3 to) {
        Vec3 line = to.subtract(from);
        double lengthSqr = line.lengthSqr();
        double t = lengthSqr == 0 ? 0 : Math.clamp(point.subtract(from).dot(line) / lengthSqr, 0, 1);
        return point.distanceTo(from.add(line.scale(t)));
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
