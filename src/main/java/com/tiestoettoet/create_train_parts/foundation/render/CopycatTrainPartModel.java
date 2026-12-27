package com.tiestoettoet.create_train_parts.foundation.render;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.simibubi.create.content.decoration.copycat.CopycatModel;
import com.simibubi.create.foundation.model.BakedModelWrapperWithData;
import com.tiestoettoet.create_train_parts.content.decoration.slidingDoor.CopycatSlidingDoorBlock;
import com.tiestoettoet.create_train_parts.foundation.render.CopycatTextures.Face;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/**
 * The block model of a copycat train part, shown while the part is closed. It
 * keeps the part's own shape and takes every texture from the copied block.
 */
public class CopycatTrainPartModel extends BakedModelWrapperWithData {

	private static final ModelProperty<ModelData> WRAPPED_DATA_PROPERTY = new ModelProperty<>();
	private static final ModelProperty<BlockPos> POS_PROPERTY = new ModelProperty<>();

	public CopycatTrainPartModel(BakedModel originalModel) {
		super(originalModel);
	}

	@Override
	protected ModelData.Builder gatherModelData(ModelData.Builder builder, BlockAndTintGetter world, BlockPos pos,
		BlockState state, ModelData blockEntityData) {
		BlockState material = blockEntityData.get(CopycatModel.MATERIAL_PROPERTY);
		// The top half of a door has no block entity and copies the bottom's,
		// and either half shows its own half of a copied door
		if (state.getBlock() instanceof CopycatSlidingDoorBlock)
			material = CopycatSlidingDoorBlock.materialAt(world, pos);
		if (!CopycatTextures.isCustom(material))
			return builder;
		return builder.with(CopycatModel.MATERIAL_PROPERTY, material)
			.with(WRAPPED_DATA_PROPERTY, CopycatTextures.wrappedData(material, world, pos, state))
			.with(POS_PROPERTY, pos.immutable());
	}

	@Nullable
	private static BlockState material(ModelData data) {
		BlockState material = data.get(CopycatModel.MATERIAL_PROPERTY);
		return CopycatTextures.isCustom(material) ? material : null;
	}

	private static ModelData wrappedData(ModelData data) {
		ModelData wrapped = data.get(WRAPPED_DATA_PROPERTY);
		return wrapped == null ? ModelData.EMPTY : wrapped;
	}

	@Override
	public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
		BlockState material = material(data);
		if (material == null)
			return super.getRenderTypes(state, rand, data);
		RenderType renderType = CopycatTextures.primaryRenderType(material, wrappedData(data));
		if (state != null && state.getBlock() instanceof CopycatSlidingDoorBlock)
			renderType = CopycatTextures.withWindows(renderType);
		return ChunkRenderTypeSet.of(renderType);
	}

	@Override
	public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
		ModelData data, @Nullable RenderType renderType) {
		BlockState material = material(data);
		if (material == null)
			return super.getQuads(state, side, rand, data, renderType);

		// The part's own model only lists its quads under its own layer
		List<BakedQuad> quads = super.getQuads(state, side, rand, data, null);
		ModelData wrappedData = wrappedData(data);
		BlockPos pos = data.get(POS_PROPERTY);
		Map<Direction, List<Face>> faces = new EnumMap<>(Direction.class);
		List<BakedQuad> result = new ArrayList<>(quads.size());
		// Block models are already turned into place by their blockstate
		Direction facing = state != null && state.hasProperty(HorizontalDirectionalBlock.FACING)
			? state.getValue(HorizontalDirectionalBlock.FACING)
			: Direction.NORTH;
		for (BakedQuad quad : quads)
			result.addAll(CopycatTextures.retexture(quad,
				direction -> faces.computeIfAbsent(direction,
					d -> CopycatTextures.resolve(material, d, wrappedData, null, pos)),
				facing, true, false));
		return result;
	}

	@Override
	public TextureAtlasSprite getParticleIcon(ModelData data) {
		BlockState material = material(data);
		if (material == null)
			return super.getParticleIcon(data);
		return CopycatTextures.modelOf(material).getParticleIcon(wrappedData(data));
	}
}
