package com.tiestoettoet.create_train_parts.content.trains.catenary;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.createmod.catnip.math.VoxelShaper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Turns rotation into power for the overhead wire. Run a shaft through it and
 * link it to a connector with catenary wire: every connector wired to it goes live
 * while it turns fast enough and the network is not overstressed.
 */
public class CatenaryGeneratorBlock extends HorizontalKineticBlock implements IBE<CatenaryGeneratorBlockEntity> {

	public static final MapCodec<CatenaryGeneratorBlock> CODEC = simpleCodec(CatenaryGeneratorBlock::new);

	public CatenaryGeneratorBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends Block> codec() {
		return CODEC;
	}

	/**
	 * The feet, the eight drum slats and the insulator on top, modelled with
	 * the axle along z. A shape can't be tilted, so the four slats turned 45
	 * degrees are built from a staircase of small boxes.
	 */
	private static final VoxelShaper SHAPE = VoxelShaper.forHorizontalAxis(Shapes.or(
		// feet
		Block.box(1, 0, 3, 15, 2, 4),
		Block.box(1, 0, 12, 15, 2, 13),
		// drum: bottom, top, sides
		Block.box(5, 1.5, 2, 11, 2.5, 14),
		Block.box(5, 13.45, 2, 11, 14.45, 14),
		Block.box(1.5, 5, 2, 2.5, 11, 14),
		Block.box(13.5, 5, 2, 14.5, 11, 14),
		// drum: the four diagonal slats, as steps of small boxes along each slat
		Block.box(10.35, 1.55, 2, 11.55, 2.75, 14),
		Block.box(10.92, 2.13, 2, 12.12, 3.33, 14),
		Block.box(11.5, 2.71, 2, 12.7, 3.91, 14),
		Block.box(12.08, 3.28, 2, 13.28, 4.48, 14),
		Block.box(12.66, 3.86, 2, 13.86, 5.06, 14),
		Block.box(13.23, 4.44, 2, 14.43, 5.64, 14),
		Block.box(10.36, 13.23, 2, 11.56, 14.43, 14),
		Block.box(10.94, 12.65, 2, 12.14, 13.85, 14),
		Block.box(11.52, 12.08, 2, 12.72, 13.28, 14),
		Block.box(12.09, 11.5, 2, 13.29, 12.7, 14),
		Block.box(12.67, 10.92, 2, 13.87, 12.12, 14),
		Block.box(13.25, 10.34, 2, 14.45, 11.54, 14),
		Block.box(1.55, 4.46, 2, 2.75, 5.66, 14),
		Block.box(2.13, 3.88, 2, 3.33, 5.08, 14),
		Block.box(2.71, 3.3, 2, 3.91, 4.5, 14),
		Block.box(3.28, 2.72, 2, 4.48, 3.92, 14),
		Block.box(3.86, 2.15, 2, 5.06, 3.35, 14),
		Block.box(4.44, 1.57, 2, 5.64, 2.77, 14),
		Block.box(1.57, 10.31, 2, 2.77, 11.51, 14),
		Block.box(2.15, 10.89, 2, 3.35, 12.09, 14),
		Block.box(2.72, 11.47, 2, 3.92, 12.67, 14),
		Block.box(3.3, 12.04, 2, 4.5, 13.24, 14),
		Block.box(3.88, 12.62, 2, 5.08, 13.82, 14),
		Block.box(4.45, 13.2, 2, 5.65, 14.4, 14),
		// insulator on top
		Block.box(6, 13.9, 6, 10, 15.9, 10),
		Block.box(6, 16.9, 6, 10, 17.9, 10),
		Block.box(7, 14.9, 7, 9, 18.9, 9)), Axis.Z);

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE.get(getRotationAxis(state));
	}

	/** Holds up blocks like a full block, so other mods' connectors (Create Crafts & Additions) stick to its sides. */
	@Override
	protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
		return Shapes.block();
	}

	public static Vec3 attachPoint(BlockPos pos) {
		return Vec3.atBottomCenterOf(pos).add(0, 17.5 / 16d, 0);
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		return state.getValue(HORIZONTAL_FACING).getAxis();
	}

	@Override
	public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
		return face.getAxis() == getRotationAxis(state);
	}

	@Override
	public Class<CatenaryGeneratorBlockEntity> getBlockEntityClass() {
		return CatenaryGeneratorBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CatenaryGeneratorBlockEntity> getBlockEntityType() {
		return CatenaryFeature.GENERATOR_ENTITY.get();
	}

}
