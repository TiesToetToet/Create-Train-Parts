package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.simibubi.create.content.decoration.girder.GirderBlock;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;
import com.tiestoettoet.create_train_parts.AllPartialModels;
import com.tiestoettoet.create_train_parts.CreateTrainParts;

import net.createmod.catnip.data.Iterate;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/**
 * Create's connected girder model with the wooden textures: the pole sides
 * join up vertically, and brackets appear on sides that hold something.
 */
public class WoodenGirderModel extends CTModel {

	public static final CTSpriteShiftEntry POLE = CTSpriteShifter.getCT(AllCTTypes.VERTICAL,
		CreateTrainParts.asResource("block/catenary/wooden_girder_pole_side"),
		CreateTrainParts.asResource("block/catenary/wooden_girder_pole_side_connected"));

	private static final ModelProperty<boolean[]> CONNECTIONS = new ModelProperty<>();

	public WoodenGirderModel(BakedModel originalModel) {
		super(originalModel, new PoleBehaviour());
	}

	@Override
	protected ModelData.Builder gatherModelData(ModelData.Builder builder, BlockAndTintGetter world, BlockPos pos,
		BlockState state, ModelData blockEntityData) {
		super.gatherModelData(builder, world, pos, state, blockEntityData);
		boolean[] connected = new boolean[4];
		for (Direction d : Iterate.horizontalDirections)
			connected[d.get2DDataValue()] = GirderBlock.isConnected(world, pos, state, d);
		return builder.with(CONNECTIONS, connected);
	}

	@Override
	public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand, ModelData extraData,
		RenderType renderType) {
		List<BakedQuad> superQuads = super.getQuads(state, side, rand, extraData, renderType);
		if (side != null || !extraData.has(CONNECTIONS))
			return superQuads;
		List<BakedQuad> quads = new ArrayList<>(superQuads);
		boolean[] connected = extraData.get(CONNECTIONS);
		for (Direction d : Iterate.horizontalDirections)
			if (connected[d.get2DDataValue()])
				quads.addAll(AllPartialModels.WOODEN_GIRDER_BRACKETS.get(d)
					.get()
					.getQuads(state, side, rand, extraData, renderType));
		return quads;
	}

	private static class PoleBehaviour extends ConnectedTextureBehaviour.Base {

		@Override
		public CTSpriteShiftEntry getShift(BlockState state, Direction direction, @Nullable TextureAtlasSprite sprite) {
			if (!state.hasProperty(GirderBlock.X))
				return null;
			return !state.getValue(GirderBlock.X) && !state.getValue(GirderBlock.Z) && direction.getAxis() != Axis.Y
				? POLE
				: null;
		}

		@Override
		public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter reader, BlockPos pos,
			BlockPos otherPos, Direction face) {
			if (other.getBlock() != state.getBlock())
				return false;
			return !other.getValue(GirderBlock.X) && !other.getValue(GirderBlock.Z);
		}

	}

}
