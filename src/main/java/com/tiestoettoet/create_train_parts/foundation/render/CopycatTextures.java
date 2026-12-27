package com.tiestoettoet.create_train_parts.foundation.render;

import com.tiestoettoet.create_train_parts.CreateTrainParts;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import javax.annotation.Nullable;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import com.simibubi.create.content.decoration.copycat.FilteredBlockAndTintGetter;
import com.tiestoettoet.create_train_parts.foundation.block.copycat.TrainPartCopycat;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.data.Iterate;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperBufferFactory;
import net.createmod.catnip.render.SuperByteBuffer;
import net.createmod.catnip.render.SuperByteBufferCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Retextures copycat train part models with the block they copy. Every face
 * that uses Create's copycat base texture is mapped onto the copied block's own
 * quad for that side, so its connected textures, rotation and tint carry over.
 */
public final class CopycatTextures {

	public static final SuperByteBufferCache.Compartment<Key> COPYCAT_PARTIAL = new SuperByteBufferCache.Compartment<>();

	private static final ResourceLocation BASE_TEXTURE = Create.asResource("block/copycat_base");
	/**
	 * Copies of the copycat base that take the copied block's top or bottom
	 * texture instead of the side the quad faces, following the quad's own
	 * UVs, so a model can show chosen pixels of it, like the edges of the
	 * copycat doors.
	 */
	private static final ResourceLocation BASE_UP_TEXTURE = CreateTrainParts.asResource("block/copycat_base_up");
	private static final ResourceLocation BASE_DOWN_TEXTURE = CreateTrainParts.asResource("block/copycat_base_down");
	/**
	 * Likewise for the copied block's front: the side the model's east face
	 * shows, as the copycat doors are modelled facing east.
	 */
	private static final ResourceLocation BASE_FRONT_TEXTURE = CreateTrainParts.asResource("block/copycat_base_front");
	private static final ResourceLocation BASE_BACK_TEXTURE = CreateTrainParts.asResource("block/copycat_base_back");
	/** Ints per vertex in the block vertex format. */
	private static final int STRIDE = 8;
	private static final int COLOR = 3;
	private static final int UV = 4;

	private CopycatTextures() {
	}

	/**
	 * How the copied block textures one side. Texture coordinates are given as
	 * a linear function of the position on that side, which also covers
	 * rotated and mirrored textures.
	 *
	 * @param tintIndex the copied quad's tint index, used by the static model
	 * @param color     the resolved tint, baked into animated parts
	 */
	public record Face(TextureAtlasSprite sprite, float us, float ut, float u0, float vs, float vt, float v0,
		int tintIndex, int color) {

		float u(float s, float t) {
			return us * s + ut * t + u0;
		}

		float v(float s, float t) {
			return vs * s + vt * t + v0;
		}
	}

	/**
	 * The copied block's faces at one position. Faces are resolved on demand,
	 * each as the layers the copied block draws on that side, such as grass
	 * with its tinted overlay.
	 */
	public static class Faces {
		private final BlockState material;
		private final ModelData wrappedData;
		private final BlockAndTintGetter level;
		private final BlockPos pos;
		private final Map<Direction, List<Face>> resolved = new EnumMap<>(Direction.class);

		Faces(BlockState material, ModelData wrappedData, BlockAndTintGetter level, BlockPos pos) {
			this.material = material;
			this.wrappedData = wrappedData;
			this.level = level;
			this.pos = pos;
		}

		public List<Face> get(Direction side) {
			if (!resolved.containsKey(side))
				resolved.put(side, resolve(material, side, wrappedData, level, pos));
			return resolved.get(side);
		}

		/**
		 * The layers of every side, indexed by {@link Direction#get3DDataValue()}.
		 */
		public List<List<Face>> all() {
			List<List<Face>> all = new ArrayList<>(6);
			for (Direction side : Iterate.directions)
				all.add(get(side));
			return all;
		}

		public RenderType renderType() {
			return primaryRenderType(material, wrappedData);
		}
	}

	public static boolean isCustom(@Nullable BlockState material) {
		return material != null && !AllBlocks.COPYCAT_BASE.has(material);
	}

	/**
	 * The copied block's faces, or null when nothing has been applied yet and
	 * the base texture should stay.
	 */
	@Nullable
	public static Faces faces(@Nullable BlockState material, BlockAndTintGetter level, BlockPos pos, BlockState state) {
		if (!isCustom(material))
			return null;
		return new Faces(material, wrappedData(material, level, pos, state), level, pos);
	}

	/**
	 * Model data for the copied block, seeing only the neighbours this part may
	 * connect its textures to.
	 */
	public static ModelData wrappedData(BlockState material, BlockAndTintGetter level, BlockPos pos, BlockState state) {
		if (!(state.getBlock() instanceof TrainPartCopycat copycat))
			return ModelData.EMPTY;
		BlockAndTintGetter filtered = new FilteredBlockAndTintGetter(level,
			target -> copycat.canConnectTexturesToward(level, pos, target, state));
		return modelOf(material).getModelData(filtered, pos, material, ModelData.EMPTY);
	}

	/**
	 * Parts are drawn in a single layer, so pick the one that suits the copied
	 * block best.
	 */
	public static RenderType primaryRenderType(BlockState material, ModelData wrappedData) {
		ChunkRenderTypeSet types = modelOf(material).getRenderTypes(material, RandomSource.create(42), wrappedData);
		if (types.contains(RenderType.translucent()))
			return RenderType.translucent();
		if (types.contains(RenderType.solid()) && !types.contains(RenderType.cutout())
			&& !types.contains(RenderType.cutoutMipped()))
			return RenderType.solid();
		return RenderType.cutoutMipped();
	}

	/**
	 * The layer for a part with windows, which need transparency even when
	 * the copied block is solid.
	 */
	public static RenderType withWindows(RenderType copied) {
		return copied == RenderType.solid() ? RenderType.cutoutMipped() : copied;
	}

	/**
	 * Every layer the copied block draws on one side, bottom first. Empty when
	 * the block draws nothing there.
	 */
	public static List<Face> resolve(BlockState material, Direction side, ModelData wrappedData,
		@Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
		BakedModel model = modelOf(material);
		long seed = pos == null ? 42 : material.getSeed(pos);
		List<BakedQuad> quads = facing(model.getQuads(material, side, RandomSource.create(seed), wrappedData, null), side);
		if (quads.isEmpty())
			quads = facing(model.getQuads(material, null, RandomSource.create(seed), wrappedData, null), side);

		List<Face> layers = new ArrayList<>(quads.size());
		for (BakedQuad quad : quads) {
			int color = -1;
			if (quad.isTinted() && level != null && pos != null)
				color = Minecraft.getInstance().getBlockColors().getColor(material, level, pos, quad.getTintIndex());
			layers.add(fromQuad(quad, side, color));
		}
		return layers;
	}

	private static List<BakedQuad> facing(List<BakedQuad> quads, Direction side) {
		List<BakedQuad> result = new ArrayList<>(2);
		for (BakedQuad quad : quads)
			if (quad.getDirection() == side)
				result.add(quad);
		return result;
	}

	private static Face fromQuad(BakedQuad quad, Direction side, int color) {
		int[] data = quad.getVertices();
		float[] s = new float[4], t = new float[4], u = new float[4], v = new float[4];
		for (int i = 0; i < 4; i++) {
			float x = Float.intBitsToFloat(data[i * STRIDE]);
			float y = Float.intBitsToFloat(data[i * STRIDE + 1]);
			float z = Float.intBitsToFloat(data[i * STRIDE + 2]);
			s[i] = faceS(side, x, z);
			t[i] = faceT(side, y, z);
			u[i] = Float.intBitsToFloat(data[i * STRIDE + UV]);
			v[i] = Float.intBitsToFloat(data[i * STRIDE + UV + 1]);
		}

		// Any three corners that span the face define the mapping
		int[][] corners = { { 0, 1, 2 }, { 0, 1, 3 }, { 0, 2, 3 }, { 1, 2, 3 } };
		for (int[] c : corners) {
			float[] uCoefficients = solve(s, t, u, c);
			float[] vCoefficients = solve(s, t, v, c);
			if (uCoefficients != null && vCoefficients != null)
				return new Face(quad.getSprite(), uCoefficients[0], uCoefficients[1], uCoefficients[2],
					vCoefficients[0], vCoefficients[1], vCoefficients[2], quad.getTintIndex(), color);
		}

		// A degenerate quad still gets the whole sprite
		TextureAtlasSprite sprite = quad.getSprite();
		return new Face(sprite, sprite.getU1() - sprite.getU0(), 0, sprite.getU0(), 0, sprite.getV1() - sprite.getV0(),
			sprite.getV0(), quad.getTintIndex(), color);
	}

	/**
	 * Solves {@code value = a * s + b * t + c} through three corners.
	 */
	@Nullable
	private static float[] solve(float[] s, float[] t, float[] value, int[] c) {
		float s0 = s[c[0]], t0 = t[c[0]];
		float ds1 = s[c[1]] - s0, dt1 = t[c[1]] - t0;
		float ds2 = s[c[2]] - s0, dt2 = t[c[2]] - t0;
		float det = ds1 * dt2 - ds2 * dt1;
		if (Math.abs(det) < 1e-6f)
			return null;
		float dv1 = value[c[1]] - value[c[0]];
		float dv2 = value[c[2]] - value[c[0]];
		float a = (dv1 * dt2 - dv2 * dt1) / det;
		float b = (ds1 * dv2 - ds2 * dv1) / det;
		return new float[] { a, b, value[c[0]] - a * s0 - b * t0 };
	}

	/**
	 * Horizontal texture coordinate of a point on a side, matching how vanilla
	 * lays out a full-block face texture.
	 */
	private static float faceS(Direction side, float x, float z) {
		return switch (side) {
			case NORTH -> 1 - x;
			case WEST -> z;
			case EAST -> 1 - z;
			default -> x;
		};
	}

	private static float faceT(Direction side, float y, float z) {
		return switch (side) {
			case UP -> z;
			case DOWN -> 1 - z;
			default -> 1 - y;
		};
	}

	/**
	 * Maps a quad drawn with the copycat base texture onto the copied block,
	 * one quad per layer. Each face takes the copied block's face in the
	 * direction it points once placed, and the texture turns along with the
	 * part, so every facing looks like the north one turned. Quads with any
	 * other texture are left alone.
	 *
	 * @param layersFor  the copied layers for a side, by direction once placed
	 * @param facing     where the part faces; parts are made facing north and
	 *                   turned clockwise into place
	 * @param byPosition true for a quad that is already in place, which takes
	 *                   the texture by where it sits in the part, like Create's
	 *                   copycats. False for a quad still modelled facing
	 *                   north, which follows its own UVs instead, since moving
	 *                   parts are modelled in other poses than their resting one
	 * @param bakeColor  whether to bake the tint into the vertices, for
	 *                   buffers that are drawn without block colors
	 */
	public static List<BakedQuad> retexture(BakedQuad quad, Function<Direction, List<Face>> layersFor,
		Direction facing, boolean byPosition, boolean bakeColor) {
		ResourceLocation sprite = quad.getSprite().contents().name();
		int turns = clockwiseTurns(facing);
		// A placed door facing east is not turned, so its east face points
		// where it faces; a partial is turned by the facing it is given.
		Direction front = turn(byPosition ? Direction.NORTH : Direction.EAST, turns);
		Direction forced = sprite.equals(BASE_UP_TEXTURE) ? Direction.UP
			: sprite.equals(BASE_DOWN_TEXTURE) ? Direction.DOWN
			: sprite.equals(BASE_FRONT_TEXTURE) ? front
			: sprite.equals(BASE_BACK_TEXTURE) ? front.getOpposite()
			: null;
		if (forced == null && !sprite.equals(BASE_TEXTURE))
			return List.of(quad);
		Direction copied = CTPartialModels.copiedSide(quad);
		// a chosen texture stays the same however the part is turned
		Direction side = forced != null ? forced
			: byPosition ? quad.getDirection()
			: turn(copied != null ? copied : quad.getDirection(), turns);
		byPosition &= forced == null;
		List<Face> layers = layersFor.apply(side);
		if (layers.isEmpty())
			return List.of(quad);

		List<BakedQuad> result = new ArrayList<>(layers.size());
		for (Face layer : layers)
			result.add(retexture(quad, layer, side, turns, byPosition, bakeColor));
		return result;
	}

	private static BakedQuad retexture(BakedQuad quad, Face face, Direction side, int turns, boolean byPosition,
		boolean bakeColor) {
		TextureAtlasSprite base = quad.getSprite();
		// Where the face would point on the same part facing north
		Direction northSide = turn(side, 4 - turns);
		int[] data = quad.getVertices().clone();
		for (int i = 0; i < 4; i++) {
			int offset = i * STRIDE;
			float s, t;
			if (byPosition) {
				float x = Float.intBitsToFloat(data[offset]);
				float y = Float.intBitsToFloat(data[offset + 1]);
				float z = Float.intBitsToFloat(data[offset + 2]);
				for (int turn = 0; turn < turns; turn++) {
					float turnedX = z;
					z = 1 - x;
					x = turnedX;
				}
				s = Mth.clamp(faceS(northSide, x, z), 0, 1);
				t = Mth.clamp(faceT(northSide, y, z), 0, 1);
			} else {
				s = (Float.intBitsToFloat(data[offset + UV]) - base.getU0()) / (base.getU1() - base.getU0());
				t = (Float.intBitsToFloat(data[offset + UV + 1]) - base.getV0()) / (base.getV1() - base.getV0());
			}
			data[offset + UV] = Float.floatToRawIntBits(face.u(s, t));
			data[offset + UV + 1] = Float.floatToRawIntBits(face.v(s, t));
			if (bakeColor && face.color() != -1)
				data[offset + COLOR] = multiply(data[offset + COLOR], face.color());
		}

		int tintIndex = bakeColor ? -1 : face.tintIndex();
		return new BakedQuad(data, tintIndex, quad.getDirection(), face.sprite(), quad.isShade(),
			quad.hasAmbientOcclusion());
	}

	private static int clockwiseTurns(Direction facing) {
		return (facing.get2DDataValue() - Direction.NORTH.get2DDataValue() + 4) % 4;
	}

	private static Direction turn(Direction side, int turns) {
		if (side.getAxis().isVertical())
			return side;
		for (int i = 0; i < turns; i++)
			side = side.getClockWise();
		return side;
	}

	/**
	 * Multiplies a vertex color, stored as ABGR, by an RGB tint.
	 */
	private static int multiply(int abgr, int rgb) {
		int r = (abgr & 0xFF) * ((rgb >> 16) & 0xFF) / 255;
		int g = ((abgr >> 8) & 0xFF) * ((rgb >> 8) & 0xFF) / 255;
		int b = ((abgr >> 16) & 0xFF) * (rgb & 0xFF) / 255;
		return (abgr & 0xFF000000) | (b << 16) | (g << 8) | r;
	}

	/**
	 * One variant of a partial built by {@link CTPartialModels}, retextured
	 * with the copied block when there is one.
	 *
	 * @param facing where the part faces; partials are modelled facing north
	 */
	@Nullable
	public static SuperByteBuffer variant(PartialModel partial, BlockState state, int variant,
		@Nullable Faces faces, Direction facing) {
		if (faces == null)
			return CTPartialModels.get(partial, state, variant);
		List<BakedQuad> quads = CTPartialModels.getQuads(partial, variant);
		if (quads == null)
			return null;
		List<List<Face>> layers = faces.all();
		return SuperByteBufferCache.getInstance()
			.get(COPYCAT_PARTIAL, new Key(partial, variant, facing, layers),
				() -> buffer(partial, state, retextureAll(quads, layers, facing)));
	}

	/**
	 * A whole partial, retextured with the copied block when there is one.
	 *
	 * @param facing where the part faces; partials are modelled facing north
	 */
	public static SuperByteBuffer partial(PartialModel partial, BlockState state, @Nullable Faces faces,
		Direction facing) {
		if (faces == null)
			return CachedBuffers.partial(partial, state);
		List<List<Face>> layers = faces.all();
		return SuperByteBufferCache.getInstance()
			.get(COPYCAT_PARTIAL, new Key(partial, -1, facing, layers),
				() -> buffer(partial, state, retextureAll(allQuads(partial.get()), layers, facing)));
	}

	private static List<BakedQuad> retextureAll(List<BakedQuad> quads, List<List<Face>> layers, Direction facing) {
		List<BakedQuad> result = new ArrayList<>(quads.size());
		for (BakedQuad quad : quads)
			result.addAll(retexture(quad, side -> layers.get(side.get3DDataValue()), facing, false, true));
		return result;
	}

	private static List<BakedQuad> allQuads(BakedModel model) {
		RandomSource random = RandomSource.create();
		List<BakedQuad> quads = new ArrayList<>(model.getQuads(null, null, random, ModelData.EMPTY, null));
		for (Direction side : Iterate.directions)
			quads.addAll(model.getQuads(null, side, random, ModelData.EMPTY, null));
		return quads;
	}

	private static SuperByteBuffer buffer(PartialModel partial, BlockState state, List<BakedQuad> quads) {
		return SuperBufferFactory.getInstance()
			.createForBlock(new CTPartialModels.QuadListModel(partial.get(), quads), state);
	}

	public static BakedModel modelOf(BlockState state) {
		return Minecraft.getInstance()
			.getBlockRenderer()
			.getBlockModel(state);
	}

	/**
	 * Buffers are shared between every part copying the same faces.
	 */
	public record Key(PartialModel partial, int variant, Direction facing, List<List<Face>> faces) {
	}
}
