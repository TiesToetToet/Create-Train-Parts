package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.trains.track.TrackBlockOutline;
import com.tiestoettoet.create_train_parts.CreateTrainParts;

import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Block outlines read straight from a block model's elements, tilted ones
 * included, the way Create draws curved track. Elements that share a rotation
 * are merged into one shape so the lines between them disappear. Only drawn,
 * never used for clicking or collision.
 */
public class ModelOutline {

	/** Planes in a model have no thickness; give them a little so they show. */
	private static final double PLANE = .1 / 16;

	private static final Map<ResourceLocation, List<Group>> CACHE = new HashMap<>();

	private record Group(VoxelShape shape, Axis axis, float angle, float ox, float oy, float oz) {}

	public static void invalidateAll() {
		CACHE.clear();
	}

	/** Draws the model's outline, starting from the block's corner in {@code ms}. */
	public static void render(ResourceLocation model, PoseStack ms, VertexConsumer vb) {
		for (Group group : CACHE.computeIfAbsent(model, ModelOutline::load)) {
			ms.pushPose();
			if (group.angle != 0)
				TransformStack.of(ms)
					.translate(group.ox, group.oy, group.oz)
					.rotateDegrees(group.angle, group.axis)
					.translate(-group.ox, -group.oy, -group.oz);
			TrackBlockOutline.renderShape(group.shape, ms, vb, null);
			ms.popPose();
		}
	}

	private static List<Group> load(ResourceLocation model) {
		ResourceLocation file = model.withPath(path -> "models/" + path + ".json");
		Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(file);
		if (resource.isEmpty())
			return List.of();

		Map<String, VoxelShape> shapes = new LinkedHashMap<>();
		Map<String, float[]> rotations = new HashMap<>();
		try (Reader reader = resource.get().openAsReader()) {
			JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
			if (!json.has("elements"))
				return List.of();
			for (JsonElement entry : json.getAsJsonArray("elements")) {
				JsonObject element = entry.getAsJsonObject();
				double[] from = vector(element.getAsJsonArray("from"));
				double[] to = vector(element.getAsJsonArray("to"));
				for (int i = 0; i < 3; i++) {
					if (to[i] - from[i] < PLANE) {
						double middle = (from[i] + to[i]) / 2;
						from[i] = middle - PLANE / 2;
						to[i] = middle + PLANE / 2;
					}
				}
				VoxelShape box = Shapes.box(from[0], from[1], from[2], to[0], to[1], to[2]);

				String key = "";
				if (element.has("rotation")) {
					JsonObject rotation = element.getAsJsonObject("rotation");
					float angle = rotation.has("angle") ? rotation.get("angle").getAsFloat() : 0;
					if (angle != 0) {
						double[] origin = vector(rotation.getAsJsonArray("origin"));
						String axis = rotation.get("axis").getAsString();
						key = axis + angle + "@" + origin[0] + "," + origin[1] + "," + origin[2];
						rotations.put(key, new float[] { Axis.byName(axis).ordinal(), angle, (float) origin[0],
							(float) origin[1], (float) origin[2] });
					}
				}
				shapes.merge(key, box, Shapes::or);
			}
		} catch (Exception e) {
			CreateTrainParts.LOGGER.warn("Could not read the outline of {}", model, e);
			return List.of();
		}

		List<Group> groups = new ArrayList<>();
		shapes.forEach((key, shape) -> {
			float[] r = rotations.get(key);
			groups.add(r == null ? new Group(shape, Axis.Y, 0, 0, 0, 0)
				: new Group(shape, Axis.values()[(int) r[0]], r[1], r[2], r[3], r[4]));
		});
		return groups;
	}

	/** A model position, in blocks. */
	private static double[] vector(JsonArray array) {
		return new double[] { array.get(0).getAsDouble() / 16, array.get(1).getAsDouble() / 16,
			array.get(2).getAsDouble() / 16 };
	}

}
