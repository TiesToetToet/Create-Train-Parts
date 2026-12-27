package com.tiestoettoet.create_train_parts.content.decoration.slidingDoor;

import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;

import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.tiestoettoet.create_train_parts.foundation.block.copycat.CopycatMaterialBehaviour;
import com.tiestoettoet.create_train_parts.foundation.mixin.SlidingDoorBlockEntityAccessor;

import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Create's sliding door block entity, which also keeps the copied blocks: one
 * for each half, since only the bottom half has a block entity.
 */
public class CopycatSlidingDoorBlockEntity extends SlidingDoorBlockEntity {

	/** The top half's material, next to the bottom half's of the usual type. */
	public static final BehaviourType<CopycatMaterialBehaviour> UPPER_MATERIAL = new BehaviourType<>();

	public CopycatSlidingDoorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		behaviours.add(new CopycatMaterialBehaviour(this));
		behaviours.add(new CopycatMaterialBehaviour(this, UPPER_MATERIAL, "Upper"));
	}

	public static BehaviourType<CopycatMaterialBehaviour> materialType(DoubleBlockHalf half) {
		return half == DoubleBlockHalf.UPPER ? UPPER_MATERIAL : CopycatMaterialBehaviour.TYPE;
	}

	@Nullable
	public BlockState getMaterial(DoubleBlockHalf half) {
		CopycatMaterialBehaviour material = getBehaviour(materialType(half));
		return material == null ? null : material.getMaterial();
	}

	@Override
	public ModelData getModelData() {
		CopycatMaterialBehaviour material = getBehaviour(CopycatMaterialBehaviour.TYPE);
		return material == null ? super.getModelData() : material.getModelData();
	}

	/** The bottom half's material. */
	@Nullable
	public BlockState getMaterial() {
		return getMaterial(DoubleBlockHalf.LOWER);
	}

	public LerpedFloat getAnimation() {
		return ((SlidingDoorBlockEntityAccessor) this).createTrainParts$getAnimation();
	}

	/** Whether the door is moving, or just stopped, and drawn by its renderer. */
	public boolean isAnimated() {
		return shouldRenderSpecial(getBlockState());
	}
}
