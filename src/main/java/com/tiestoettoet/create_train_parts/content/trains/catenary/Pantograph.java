package com.tiestoettoet.create_train_parts.content.trains.catenary;

import java.util.function.Consumer;

import com.tiestoettoet.create_train_parts.AllPartialModels;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.createmod.catnip.math.AngleHelper;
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

	public static final float FOLDED = 4;
	public static final float MAX_ANGLE = 75;
	/** How far the item shows it raised. */
	public static final float ITEM_ANGLE = 25;

	/** Highest the head reaches above the bottom of the block, in blocks. */
	public static final double MAX_RISE = headTop(MAX_ANGLE) / 16;
	/** How far sideways of the pantograph the wire may run and still touch the head. */
	public static final double REACH = .8;

	private static double headTop(float angle) {
		return HEAD_TOP + (LOWER + UPPER) * Math.sin(Math.toRadians(angle));
	}

	/** The arm angle that puts the top of the head at this height above the block's bottom. */
	public static float angleFor(double rise) {
		double sin = (rise * 16 - HEAD_TOP) / (LOWER + UPPER);
		float angle = (float) Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, sin))));
		return Math.max(FOLDED, Math.min(MAX_ANGLE, angle));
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
		PartialModel lowerArm = wooden ? AllPartialModels.WOODEN_PANTOGRAPH_LOWER_ARM : AllPartialModels.PANTOGRAPH_LOWER_ARM;
		PartialModel middle = wooden ? AllPartialModels.WOODEN_PANTOGRAPH_MIDDLE : AllPartialModels.PANTOGRAPH_MIDDLE;
		PartialModel upperArm = wooden ? AllPartialModels.WOODEN_PANTOGRAPH_UPPER_ARM : AllPartialModels.PANTOGRAPH_UPPER_ARM;
		PartialModel head = wooden ? AllPartialModels.WOODEN_PANTOGRAPH_HEAD : AllPartialModels.PANTOGRAPH_HEAD;

		double radians = Math.toRadians(angle);
		float sin = (float) Math.sin(radians);
		float cos = (float) Math.cos(radians);

		// the middle joint, and where it sits when folded
		float elbowY = HINGE_Y + LOWER * sin;
		float elbowZ = HINGE_Z - LOWER * cos;
		float foldedElbowZ = HINGE_Z - LOWER;
		float pivotY = elbowY + UPPER_PIVOT_Y;
		float pivotZ = elbowZ + UPPER_PIVOT_Z;
		float foldedPivotY = HINGE_Y + UPPER_PIVOT_Y;
		float foldedPivotZ = foldedElbowZ + UPPER_PIVOT_Z;
		float headY = pivotY + UPPER * sin;
		float headZ = pivotZ + UPPER * cos;
		// aim the bars at the carriers, a little steeper than the lower arm
		float headShiftY = headY - foldedPivotY;
		float headShiftZ = headZ - foldedPivotZ - UPPER;
		float barPitch = (float) Math.toDegrees(Math.atan2(HEAD_ANCHOR_Y + headShiftY - pivotY,
			HEAD_ANCHOR_Z + headShiftZ - pivotZ));

		drawer.draw(lowerArm, t -> facing(t, yRot)
			.translate(8 / 16f, HINGE_Y / 16, HINGE_Z / 16)
			.rotateXDegrees(angle)
			.translate(-8 / 16f, -HINGE_Y / 16, -HINGE_Z / 16));

		drawer.draw(middle, t -> facing(t, yRot)
			.translate(0, (elbowY - HINGE_Y) / 16, (elbowZ - foldedElbowZ) / 16));

		for (int side = 0; side < 2; side++) {
			float barX = BAR_X + side * BAR_GAP;
			float splay = side == 0 ? -SPLAY : SPLAY;
			drawer.draw(upperArm, t -> facing(t, yRot)
				.translate(barX / 16, pivotY / 16, pivotZ / 16)
				.rotateXDegrees(-barPitch)
				.rotateYDegrees(splay)
				.translate(-BAR_X / 16, -foldedPivotY / 16, -foldedPivotZ / 16));
		}

		drawer.draw(head, t -> facing(t, yRot)
			.translate(0, headShiftY / 16, headShiftZ / 16));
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
