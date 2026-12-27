package com.tiestoettoet.create_train_parts.content.trains.bellow;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.tiestoettoet.create_train_parts.compat.sable.SableBellowConnections;
import com.tiestoettoet.create_train_parts.foundation.collision.BellowSize;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import java.util.List;

public class BellowBlockEntity extends SmartBlockEntity {

    public BellowBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Nullable
    private VoxelShape passageShape;
    private long passageShapeTick = Long.MIN_VALUE;

    @Override
    public void onLoad() {
        super.onLoad();
        // Bellows on Sable sub-levels are paired there: drawn on the client,
        // collided with on both sides.
        if (level != null)
            SableBellowConnections.onLoad(this);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (level != null)
            SableBellowConnections.onUnload(this);
    }

    /**
     * The half of the passage to a bellow on another Sable sub-level that
     * entities collide with, or null. Worked out once a tick, since collision
     * shapes are asked for many times in one.
     */
    @Nullable
    public VoxelShape getSablePassageShape() {
        if (level == null)
            return null;
        long tick = level.getGameTime();
        if (tick != passageShapeTick) {
            passageShapeTick = tick;
            passageShape = SableBellowConnections.passageShape(this);
        }
        return passageShape;
    }

    public BellowSize getSize() {
        return BellowBlock.getSize(getBlockState());
    }

    @Override
    protected AABB createRenderBoundingBox() {
        BellowSize size = getSize();
        return new AABB(worldPosition).inflate(size.width(), 0, size.width())
                .expandTowards(0, size.height(), 0);
    }
}
