package com.tiestoettoet.create_train_parts.content.trains.speedSign;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.google.common.collect.ImmutableList;
import com.simibubi.create.api.contraption.transformable.TransformableBlockEntity;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.trains.track.TrackTargetingBehaviour;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBoard;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsFormatter;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class SpeedSignBlockEntity extends SmartBlockEntity implements TransformableBlockEntity {

	/** The limit goes up in steps of this many kilo-blocks per hour. */
	public static final int STEP = 5;
	public static final int MAX_STEPS = 40;
	public static final int DEFAULT_STEPS = 12;

	public TrackTargetingBehaviour<SpeedSignPoint> edgePoint;
	private ScrollValueBehaviour limit;

	public SpeedSignBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		behaviours.add(edgePoint = new TrackTargetingBehaviour<>(this, AllEdgePointTypes.SPEED_SIGN));
		limit = new LimitBehaviour(this).between(0, MAX_STEPS)
			.withFormatter(steps -> format(steps * STEP))
			.withCallback(steps -> onLimitChanged());
		limit.setValue(DEFAULT_STEPS);
		behaviours.add(limit);
	}

	public static String format(int limit) {
		return limit == 0 ? Component.translatable("create_train_parts.speed_sign.none").getString()
			: Component.translatable("create_train_parts.speed_sign.value", limit).getString();
	}

	/** Kilo-blocks per hour, 0 for no limit. */
	public int getLimit() {
		return limit.getValue() * STEP;
	}

	private void onLimitChanged() {
		if (level == null || level.isClientSide)
			return;
		SpeedSignPoint point = getPoint();
		if (point != null)
			point.setLimit(getLimit());
	}

	@Nullable
	public SpeedSignPoint getPoint() {
		return edgePoint.getEdgePoint();
	}

	@Override
	protected AABB createRenderBoundingBox() {
		return new AABB(Vec3.atLowerCornerOf(worldPosition), Vec3.atLowerCornerOf(edgePoint.getGlobalPosition()))
			.inflate(2);
	}

	@Override
	public void transform(BlockEntity be, StructureTransform transform) {
		edgePoint.transform(be, transform);
	}

	/** Shows the limit in kilo-blocks per hour on the value board too. */
	private static class LimitBehaviour extends ScrollValueBehaviour {

		LimitBehaviour(SmartBlockEntity be) {
			super(Component.translatable("create_train_parts.speed_sign.limit"), be, new BoardSlot());
		}

		@Override
		public ValueSettingsBoard createBoard(Player player, BlockHitResult hitResult) {
			return new ValueSettingsBoard(label, max, 4, ImmutableList.of(Component.literal("kb/h")),
				new ValueSettingsFormatter(settings -> Component.literal(format(settings.value() * STEP))));
		}

	}

	/** The value box sits on the front of the board, wherever the board is. */
	private static class BoardSlot extends ValueBoxTransform.Sided {

		private float frontZ = 8;

		@Override
		public Vec3 getLocalOffset(net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockState state) {
			frontZ = SpeedSignBlock.boardFront(state);
			return super.getLocalOffset(level, pos, state);
		}

		@Override
		protected Vec3 getSouthLocation() {
			return VecHelper.voxelSpace(8, 10, 16.5 - frontZ);
		}

		@Override
		protected boolean isSideActive(BlockState state, Direction direction) {
			return direction == state.getValue(SpeedSignBlock.FACING);
		}

	}

}
