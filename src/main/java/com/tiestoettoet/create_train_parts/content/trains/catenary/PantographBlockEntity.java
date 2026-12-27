package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.util.List;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the arms while the pantograph is not on a train: folded, or raised
 * when clicked, just for show: half way, or up to a live wire above it.
 */
public class PantographBlockEntity extends SmartBlockEntity {

	private final LerpedFloat angle = LerpedFloat.linear().startWithValue(Pantograph.FOLDED);

	public PantographBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	@Override
	public void tick() {
		super.tick();
		if (level != null && level.isClientSide)
			angle.chase(targetAngle(), .15, LerpedFloat.Chaser.EXP);
		angle.tickChaser();
	}

	private float targetAngle() {
		if (!getBlockState().getValue(PantographBlock.RAISED))
			return Pantograph.FOLDED;
		BlockState state = getBlockState();
		int width = Pantograph.width(state);
		double rise = ClientCatenary.liveWireRise(level, Vec3.atBottomCenterOf(worldPosition), Pantograph.reach(state),
			Pantograph.maxRise(width));
		return Double.isNaN(rise) ? Pantograph.showAngle(width) : Pantograph.angleFor(rise, width);
	}

	public float getAngle(float partialTicks) {
		return angle.getValue(partialTicks);
	}

	@Override
	protected AABB createRenderBoundingBox() {
		return new AABB(worldPosition).inflate(1).expandTowards(0, 2, 0);
	}

}
