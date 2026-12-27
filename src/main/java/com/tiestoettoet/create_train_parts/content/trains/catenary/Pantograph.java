package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.util.function.Consumer;

import com.tiestoettoet.create_train_parts.AllPartialModels;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.createmod.catnip.math.AngleHelper;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.level.block.Block;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The folding arms of a pantograph, modelled facing north and folded flat:
 * the lower arm is hinged at the back and reaches forward to the middle
 * joint, the two upper bars run back from there to the head. Raising the
 * pantograph turns the lower arm up by some angle and the upper bars down by
 * the same angle, so the head stays above the hinge. All lengths in pixels,
 * matching the model files.
 */
public class Pantograph {

	static final float HINGE_Y = 2;
	static final float HINGE_Z = 11.5f;
	/** From the hinge to the middle joint. */
	static final float LOWER = 15;
	/** Where the upper bars turn, relative to the middle joint. */
	static final float UPPER_PIVOT_Y = 1;
	static final float UPPER_PIVOT_Z = 1.5f;
	/** From the upper pivot to the head. */
	static final float UPPER = 15.5f;
	/** The left bar's centre in its model, the right one is this far over. */
	static final float BAR_X = 6.5f;
	static final float BAR_GAP = 3;
	/** How far the upper bars spread apart towards the head, in degrees. */
	static final float SPLAY = 11;
	/** Where the upper bars meet the head when folded: the middle of the carriers. */
	static final float HEAD_ANCHOR_Y = 3.5f;
	static final float HEAD_ANCHOR_Z = 13;
	/** The top of the contact strips when folded. */
	static final float HEAD_TOP = 5;
	/** Where the straight part of the strips starts and ends, before the horns. */
	static final float STRIP_START = 1, STRIP_END = 15;
	/** How far each carrier, under the strips, moves out per extra block of width. */
	static final float CARRIER_SHIFT = 4;
	/** How much longer the arms are on a head two blocks wide, so it stands taller. */
	static final float WIDE_ARM_SCALE = 1.25f;

	public static final float FOLDED = 4;
	public static final float MAX_ANGLE = 75;
	/** How far the item shows it raised. */
	public static final float ITEM_ANGLE = 25;

	/** Highest a head one block wide reaches above the bottom of the block, in blocks. */
	public static final double MAX_RISE = maxRise(1);
	/** How far a placed pantograph raises its arms when clicked: half the way up. */
	public static final float SHOW_ANGLE = showAngle(1);
	/** How far sideways of the pantograph the wire may run and still touch a head one block wide. */
	public static final double REACH = .8;

	/** How many blocks wide the head is. */
	public static int width(BlockState state) {
		return state.hasProperty(PantographBlock.WIDTH) ? state.getValue(PantographBlock.WIDTH) : 1;
	}

	/** How far sideways the wire may run and still touch the head: further on wider heads. */
	public static double reach(BlockState state) {
		return REACH + (width(state) - 1) / 2.0;
	}

	/** How much longer the arms are than in their models, for a head this many blocks wide. */
	static float armScale(int width) {
		return width > 1 ? WIDE_ARM_SCALE : 1;
	}

	/** From the hinge to the middle joint, for a head this many blocks wide. */
	static float lower(int width) {
		return LOWER * armScale(width);
	}

	/** From the upper pivot to the head, for a head this many blocks wide. */
	static float upper(int width) {
		return UPPER * armScale(width);
	}

	private static double headTop(float angle, int width) {
		return HEAD_TOP + (lower(width) + upper(width)) * Math.sin(Math.toRadians(angle));
	}

	/** Highest the head reaches above the bottom of the block, in blocks. */
	public static double maxRise(int width) {
		return headTop(MAX_ANGLE, width) / 16;
	}

	public static double maxRise(BlockState state) {
		return maxRise(width(state));
	}

	/** How far a placed pantograph raises its arms when clicked: half the way up. */
	public static float showAngle(int width) {
		return angleFor(maxRise(width) / 2, width);
	}

	/** The arm angle that puts the top of a head one block wide at this height above the block's bottom. */
	public static float angleFor(double rise) {
		return angleFor(rise, 1);
	}

	/** The arm angle that puts the top of the head at this height above the block's bottom. */
	public static float angleFor(double rise, int width) {
		double sin = (rise * 16 - HEAD_TOP) / (lower(width) + upper(width));
		float angle = (float) Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, sin))));
		return Math.max(FOLDED, Math.min(MAX_ANGLE, angle));
	}

	/**
	 * The arms and head raised to this angle, as a shape facing north: small
	 * boxes along each arm, kept inside the block sideways.
	 */
	public static VoxelShape raisedShape(float angle, int width) {
		double radians = Math.toRadians(angle);
		double sin = Math.sin(radians);
		double cos = Math.cos(radians);
		double elbowY = HINGE_Y + lower(width) * sin;
		double elbowZ = HINGE_Z - lower(width) * cos;
		double pivotY = elbowY + UPPER_PIVOT_Y;
		double pivotZ = elbowZ + UPPER_PIVOT_Z;
		double headY = pivotY + upper(width) * sin;
		double headZ = pivotZ + upper(width) * cos;
		double headShiftY = headY - (HINGE_Y + UPPER_PIVOT_Y);
		double headShiftZ = headZ - (HINGE_Z - LOWER + UPPER_PIVOT_Z) - UPPER;

		VoxelShape shape = Shapes.empty();
		shape = Shapes.or(shape, armShape(HINGE_Y, HINGE_Z, elbowY, elbowZ, 4, 12));
		shape = Shapes.or(shape, armShape(pivotY, pivotZ, headY - 1.5, headZ, 5, 11));
		// the head: its carriers and contact strips
		shape = Shapes.or(shape, box(0, 3 + headShiftY, 10 + headShiftZ, 16, HEAD_TOP + headShiftY, 16 + headShiftZ));
		return shape;
	}

	/** Small boxes along an arm from one point to another, in pixels. */
	private static VoxelShape armShape(double y1, double z1, double y2, double z2, double minX, double maxX) {
		VoxelShape shape = Shapes.empty();
		int steps = 6;
		for (int i = 0; i <= steps; i++) {
			double y = y1 + (y2 - y1) * i / steps;
			double z = z1 + (z2 - z1) * i / steps;
			shape = Shapes.or(shape, box(minX, y - 1, z - 1, maxX, y + 1, z + 1));
		}
		return shape;
	}

	/** A box in pixels, cut to the block sideways and kept above its bottom. */
	private static VoxelShape box(double x1, double y1, double z1, double x2, double y2, double z2) {
		z1 = Mth.clamp(z1, 0, 16);
		z2 = Mth.clamp(z2, 0, 16);
		y1 = Math.max(0, y1);
		if (z2 - z1 < .01 || y2 - y1 < .01)
			return Shapes.empty();
		return Block.box(Mth.clamp(x1, 0, 16), y1, z1, Mth.clamp(x2, 0, 16), y2, z2);
	}

	/** Draws one part after the given transform has placed it. */
	public interface PartDrawer {
		void draw(PartialModel model, Consumer<TransformStack<?>> transform);
	}

	/**
	 * Draws the moving parts. The transforms start from the block's corner;
	 * {@code yRot} turns the pantograph about the block's centre.
	 */
	public static boolean isWooden(BlockState state) {
		return state.getBlock() instanceof PantographBlock block && block.isWooden();
	}

	public static void render(float yRot, float angle, boolean wooden, PartDrawer drawer) {
		render(yRot, angle, wooden, 1, drawer);
	}

	/** As above, with a head this many blocks wide. */
	public static void render(float yRot, float angle, boolean wooden, int width, PartDrawer drawer) {
		PartialModel lowerArm = wooden ? AllPartialModels.WOODEN_PANTOGRAPH_LOWER_ARM : AllPartialModels.PANTOGRAPH_LOWER_ARM;
		PartialModel middle = wooden ? AllPartialModels.WOODEN_PANTOGRAPH_MIDDLE : AllPartialModels.PANTOGRAPH_MIDDLE;
		PartialModel upperArm = wooden ? AllPartialModels.WOODEN_PANTOGRAPH_UPPER_ARM : AllPartialModels.PANTOGRAPH_UPPER_ARM;
		PartialModel head = wooden ? AllPartialModels.WOODEN_PANTOGRAPH_HEAD : AllPartialModels.PANTOGRAPH_HEAD;

		double radians = Math.toRadians(angle);
		float sin = (float) Math.sin(radians);
		float cos = (float) Math.cos(radians);

		// the middle joint, and where it sits when folded in the models
		float armScale = armScale(width);
		float lower = lower(width);
		float upper = upper(width);
		float elbowY = HINGE_Y + lower * sin;
		float elbowZ = HINGE_Z - lower * cos;
		float foldedElbowZ = HINGE_Z - LOWER;
		float pivotY = elbowY + UPPER_PIVOT_Y;
		float pivotZ = elbowZ + UPPER_PIVOT_Z;
		float foldedPivotY = HINGE_Y + UPPER_PIVOT_Y;
		float foldedPivotZ = foldedElbowZ + UPPER_PIVOT_Z;
		float headY = pivotY + upper * sin;
		float headZ = pivotZ + upper * cos;
		// aim the bars at the carriers, a little steeper than the lower arm
		float headShiftY = headY - foldedPivotY;
		float headShiftZ = headZ - foldedPivotZ - UPPER;
		float barPitch = (float) Math.toDegrees(Math.atan2(HEAD_ANCHOR_Y + headShiftY - pivotY,
			HEAD_ANCHOR_Z + headShiftZ - pivotZ));

		drawer.draw(lowerArm, t -> facing(t, yRot)
			.translate(8 / 16f, HINGE_Y / 16, HINGE_Z / 16)
			.rotateXDegrees(angle)
			.scale(1, 1, armScale)
			.translate(-8 / 16f, -HINGE_Y / 16, -HINGE_Z / 16));

		drawer.draw(middle, t -> facing(t, yRot)
			.translate(0, (elbowY - HINGE_Y) / 16, (elbowZ - foldedElbowZ) / 16));

		// On a wider head the carriers sit further out: the upper bars spread
		// further, and grow to still reach as far towards the head, which their
		// longer length puts further out too.
		float carrierShift = CARRIER_SHIFT * (Math.max(1, width) - 1);
		double splayRadians = Math.toRadians(SPLAY);
		double sideways = UPPER * Math.sin(splayRadians) + carrierShift;
		double along = upper * Math.cos(splayRadians);
		float barSplay = (float) Math.toDegrees(Math.atan2(sideways, along));
		float barStretch = (float) (Math.hypot(sideways, along) / UPPER);
		for (int side = 0; side < 2; side++) {
			float barX = BAR_X + side * BAR_GAP;
			float splay = side == 0 ? -barSplay : barSplay;
			drawer.draw(upperArm, t -> facing(t, yRot)
				.translate(barX / 16, pivotY / 16, pivotZ / 16)
				.rotateXDegrees(-barPitch)
				.rotateYDegrees(splay)
				.scale(1, 1, barStretch)
				.translate(-BAR_X / 16, -foldedPivotY / 16, -foldedPivotZ / 16));
		}

		if (width <= 1) {
			drawer.draw(head, t -> facing(t, yRot)
				.translate(0, headShiftY / 16, headShiftZ / 16));
			return;
		}

		// Wider heads: the straight strips are stretched about the middle, the
		// bent horns at their ends moved out with them, and the carriers under
		// them moved out part of the way.
		drawer.draw(wooden ? AllPartialModels.WOODEN_PANTOGRAPH_HEAD_FRAME_LEFT : AllPartialModels.PANTOGRAPH_HEAD_FRAME_LEFT,
			t -> facing(t, yRot)
				.translate(-carrierShift / 16, headShiftY / 16, headShiftZ / 16));
		drawer.draw(wooden ? AllPartialModels.WOODEN_PANTOGRAPH_HEAD_FRAME_RIGHT : AllPartialModels.PANTOGRAPH_HEAD_FRAME_RIGHT,
			t -> facing(t, yRot)
				.translate(carrierShift / 16, headShiftY / 16, headShiftZ / 16));
		float stretch = (16f * width - 2) / (STRIP_END - STRIP_START);
		drawer.draw(wooden ? AllPartialModels.WOODEN_PANTOGRAPH_HEAD_STRIPS : AllPartialModels.PANTOGRAPH_HEAD_STRIPS,
			t -> facing(t, yRot)
				.translate(.5f, headShiftY / 16, headShiftZ / 16)
				.scale(stretch, 1, 1)
				.translate(-.5f, 0, 0));
		float shift = (width - 1) / 2f;
		drawer.draw(wooden ? AllPartialModels.WOODEN_PANTOGRAPH_HEAD_HORN_LEFT : AllPartialModels.PANTOGRAPH_HEAD_HORN_LEFT,
			t -> facing(t, yRot)
				.translate(-shift, headShiftY / 16, headShiftZ / 16));
		drawer.draw(wooden ? AllPartialModels.WOODEN_PANTOGRAPH_HEAD_HORN_RIGHT : AllPartialModels.PANTOGRAPH_HEAD_HORN_RIGHT,
			t -> facing(t, yRot)
				.translate(shift, headShiftY / 16, headShiftZ / 16));
	}

	/** The turn that points the north-facing models the way the block faces. */
	public static float yRot(BlockState state) {
		return AngleHelper.horizontalAngle(state.getValue(HorizontalDirectionalBlock.FACING)) + 180;
	}

	private static TransformStack<?> facing(TransformStack<?> t, float yRot) {
		t.center()
			.rotateYDegrees(yRot)
			.uncenter();
		return t;
	}

}
