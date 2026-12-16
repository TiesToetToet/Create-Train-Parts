package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.util.function.DoubleFunction;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Draws wires as thin square tubes: feeders as one sagging cable, catenaries with messenger, contact wire and droppers. */
public class WireRenderer {

	private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png");
	private static final int SEGMENTS_PER_BLOCK = 1;

	private static final float DROPPER_HALF = .5f / 32f;

	/** The catenary is black; plain cables, feeders and Power Cable, are copper. */
	private static final int CONTACT_COLOUR = 0x1A1A1A;
	private static final int FEEDER_COLOUR = 0xA8653A;

	public static void render(Level level, BlockPos origin, Wire wire, PoseStack ms, MultiBufferSource buffer) {
		VertexConsumer vc = buffer.getBuffer(RenderType.entitySolid(TEXTURE));
		Matrix4f pose = ms.last().pose();
		PoseStack.Pose normals = ms.last();

		int colour = wire.feeder() ? FEEDER_COLOUR : CONTACT_COLOUR;
		float r = (colour >> 16 & 0xFF) / 255f, g = (colour >> 8 & 0xFF) / 255f, b = (colour & 0xFF) / 255f;
		float half = (wire.feeder() ? 1.5f : 1f) / 32f;

		Vec3 offset = Vec3.atLowerCornerOf(origin);
		int segments = Math.max(4, (int) (wire.from().distanceTo(wire.to()) * SEGMENTS_PER_BLOCK));
		line(level, vc, pose, normals, wire::at, segments, offset, half, r, g, b);
		if (wire.feeder())
			return;

		line(level, vc, pose, normals, wire::contactAt, segments, offset, half, r, g, b);
		// a drop straight down under each connector, then the droppers along the span
		for (double t : ends(wire.dropperPositions())) {
			Vec3 top = wire.at(t);
			Vec3 bottom = wire.contactAt(t);
			int light = LevelRenderer.getLightColor(level, BlockPos.containing(bottom));
			tube(vc, pose, normals, top.subtract(offset), bottom.subtract(offset), DROPPER_HALF, r, g, b, light);
		}
	}

	private static double[] ends(double[] positions) {
		double[] all = new double[positions.length + 2];
		all[0] = 0;
		all[all.length - 1] = 1;
		System.arraycopy(positions, 0, all, 1, positions.length);
		return all;
	}

	private static void line(Level level, VertexConsumer vc, Matrix4f pose, PoseStack.Pose normals,
		DoubleFunction<Vec3> shape, int segments, Vec3 offset, float half, float r, float g, float b) {
		Vec3 previous = shape.apply(0);
		for (int i = 1; i <= segments; i++) {
			Vec3 next = shape.apply(i / (double) segments);
			int light = LevelRenderer.getLightColor(level, BlockPos.containing(previous.add(next).scale(.5)));
			tube(vc, pose, normals, previous.subtract(offset), next.subtract(offset), half, r, g, b, light);
			previous = next;
		}
	}

	private static void tube(VertexConsumer vc, Matrix4f pose, PoseStack.Pose normals, Vec3 a, Vec3 b, float half,
		float r, float g, float bl, int light) {
		Vec3 along = b.subtract(a).normalize();
		// overlap the next segment by the wire's thickness, so no gap opens where the wire bends
		a = a.subtract(along.scale(half));
		b = b.add(along.scale(half));
		Vec3 side = along.cross(new Vec3(0, 1, 0));
		side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();
		Vec3 up = side.cross(along).normalize();
		side = side.scale(half);
		up = up.scale(half);

		Vec3[] corners = { side.add(up), side.scale(-1).add(up), side.scale(-1).subtract(up), side.subtract(up) };
		for (int i = 0; i < 4; i++) {
			Vec3 c1 = corners[i];
			Vec3 c2 = corners[(i + 1) % 4];
			Vec3 normal = c1.add(c2).normalize();
			vertex(vc, pose, normals, a.add(c1), normal, r, g, bl, light);
			vertex(vc, pose, normals, a.add(c2), normal, r, g, bl, light);
			vertex(vc, pose, normals, b.add(c2), normal, r, g, bl, light);
			vertex(vc, pose, normals, b.add(c1), normal, r, g, bl, light);
		}
	}

	private static void vertex(VertexConsumer vc, Matrix4f pose, PoseStack.Pose normals, Vec3 p, Vec3 n, float r,
		float g, float b, int light) {
		vc.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
			.setColor(r, g, b, 1)
			.setUv(.5f, .5f)
			.setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(light)
			.setNormal(normals, (float) n.x, (float) n.y, (float) n.z);
	}

}
