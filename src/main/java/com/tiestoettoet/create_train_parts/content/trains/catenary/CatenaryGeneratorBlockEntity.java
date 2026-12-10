package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.util.List;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class CatenaryGeneratorBlockEntity extends KineticBlockEntity {

	/** Slowest speed, in rpm, that still powers the wire. */
	public static final float MIN_SPEED = 16;

	public CatenaryNodeBehaviour node;
	/** Null until the first tick, so a stale saved state is always corrected. */
	private Boolean running;

	public CatenaryGeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** Blue sparks around the axle while it turns fast enough, more the faster it spins. */
	private void sparkInside() {
		float speed = Math.abs(getSpeed());
		if (speed < MIN_SPEED || isOverStressed())
			return;
		RandomSource random = level.random;
		// one or two a tick at the slowest, up to about six at full speed
		int count = 1 + random.nextInt(2) + (int) (random.nextFloat() * speed / 64);
		Axis axis = getBlockState().getValue(CatenaryGeneratorBlock.HORIZONTAL_FACING).getAxis();
		Vec3 centre = Vec3.atCenterOf(worldPosition);
		for (int i = 0; i < count; i++) {
			double along = (random.nextDouble() - .5) * 10 / 16;
			double turn = random.nextDouble() * Math.PI * 2;
			double radius = (1.5 + random.nextDouble() * 3) / 16;
			double across = Math.cos(turn) * radius;
			double up = Math.sin(turn) * radius;
			Vec3 pos = axis == Axis.X ? centre.add(along, up, across) : centre.add(across, up, along);
			PantographSparks.spawn(pos, new Vec3((random.nextDouble() - .5) * .05, (random.nextDouble() - .5) * .05,
				(random.nextDouble() - .5) * .05));
		}
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		behaviours.add(node = new CatenaryNodeBehaviour(this, true,
			() -> CatenaryGeneratorBlock.attachPoint(worldPosition)));
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		if (level.isClientSide) {
			sparkInside();
			return;
		}
		boolean nowRunning = Math.abs(getSpeed()) >= MIN_SPEED && !isOverStressed();
		if (running != null && nowRunning == running)
			return;
		running = nowRunning;
		CatenaryNetwork.get((ServerLevel) level).setRunning(worldPosition, running);
	}

}
