package com.tiestoettoet.create_train_parts;

import net.createmod.catnip.data.Iterate;

import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.simibubi.create.Create;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.kinetics.gantry.GantryShaftBlock;
import com.simibubi.create.content.logistics.box.PackageStyles;
import com.simibubi.create.content.logistics.box.PackageStyles.PackageStyle;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.data.Couple;
import net.createmod.catnip.lang.Lang;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
public class AllPartialModels {

//    public static final PartialModel
//
//        STEPS = new
//
//
//    ;

//    public static final Map<ResourceLocation, Couple<PartialModel>> TRAIN_STEP = new HashMap<>();

    public static final Map<ResourceLocation, PartialModel> TRAIN_STEP = new HashMap<>();
    public static final Map<ResourceLocation, PartialModel> TRAIN_STEP_SLIDE = new HashMap<>();
    public static final Map<ResourceLocation, PartialModel> TRAIN_STEP_PIVOT = new HashMap<>();
    public static final Map<ResourceLocation, PartialModel> TRAIN_STEP_MOVE = new HashMap<>();
    public static final Map<ResourceLocation, PartialModel> TRAIN_STEP_FLAP= new HashMap<>();

    public static final Map<ResourceLocation, PartialModel> TRAIN_SLIDE = new HashMap<>();
    public static final Map<ResourceLocation, PartialModel> TRAIN_SLIDE_BOTTOM = new HashMap<>();
    public static final Map<ResourceLocation, PartialModel> TRAIN_SLIDE_CENTRE = new HashMap<>();
    public static final Map<ResourceLocation, PartialModel> TRAIN_SLIDE_TOP = new HashMap<>();

    public static final Map<ResourceLocation, PartialModel> SLIDING_WINDOW = new HashMap<>();
    public static final Map<ResourceLocation, PartialModel> SLIDING_WINDOW_UP = new HashMap<>();
    public static final Map<ResourceLocation, PartialModel> SLIDING_WINDOW_RIGHT = new HashMap<>();
    public static final Map<ResourceLocation, PartialModel> SLIDING_WINDOW_DOWN = new HashMap<>();
    public static final Map<ResourceLocation, PartialModel> SLIDING_WINDOW_LEFT = new HashMap<>();
    public static final Map<ResourceLocation, PartialModel> SLIDING_WINDOW_BACK = new HashMap<>();
    /** Keyed by material and face, as in "glass_up"; modelled in the bottom of the block. */
    public static final Map<String, PartialModel> SLIDING_HATCH = new HashMap<>();
    /** The halves of a copycat door, as in "copycat_door_top", drawn while it slides. */
    public static final Map<String, PartialModel> COPYCAT_DOOR_HALVES = new HashMap<>();
    /** The leaves of a copycat folding door by half, as in "copycat_folding_door_left_top". */
    public static final Map<String, PartialModel> COPYCAT_DOOR_FOLDS = new HashMap<>();
    public static final PartialModel ARM = block("crossing/arm");
    public static final PartialModel ARM_1 = block("crossing/arm_1");
    public static final PartialModel ARM_2 = block("crossing/arm_2");
    public static final PartialModel ARM_FLIPPED = block("crossing/arm_flipped");
    public static final PartialModel ARM_FLIPPED_1 = block("crossing/arm_flipped_1");
    public static final PartialModel ARM_FLIPPED_2 = block("crossing/arm_flipped_2");
    public static final PartialModel ARM_EXTENDER_1 = block("crossing/arm_extender_1");
    public static final PartialModel ARM_EXTENDER_2 = block("crossing/arm_extender_2");
    public static final PartialModel ARM_EXTENDER_FLIPPED_1 = block("crossing/arm_extender_flipped_1");
    public static final PartialModel ARM_EXTENDER_FLIPPED_2 = block("crossing/arm_extender_flipped_2");
    public static final PartialModel CROSSING_LAMP = block("crossing/lamp");
    public static final PartialModel LIGHTS = block("crossing/lights");
    public static final PartialModel LIGHTS_FLIPPED = block("crossing/lights_flipped");

	public static final PartialModel BELL_HOLDER = block("crossing/bell_holder");
	public static final PartialModel BELL = block("crossing/bell");
    public static final PartialModel BELLOW_CABLE = block("bellow/bellow_cable");
    public static final PartialModel BELLOW_END_BOTTOM = block("bellow/bellow_end_bottom");
    public static final PartialModel BELLOW_END_TOP = block("bellow/bellow_end_top");
    public static final PartialModel BELLOW_END_LEFT = block("bellow/bellow_end_left");
    public static final PartialModel BELLOW_END_RIGHT = block("bellow/bellow_end_right");
	public static final PartialModel BELLOW_ARROW = block("bellow/arrow");
	// Point at Create's small bogey for now; replace the model files to give it its own look
	// A Jacobs bogey on its own, with a coupler on each end that is coupled.
	// The couplers are named by where they are modelled: back at -z, which
	// faces the carriage ahead, and front at +z
	public static final PartialModel JACOBS_BOGEY_SINGLE = block("jacobs_bogey/single_main");
	public static final PartialModel JACOBS_BOGEY_COUPLER_AHEAD = block("jacobs_bogey/single_couple_back");
	public static final PartialModel JACOBS_BOGEY_COUPLER_BEHIND = block("jacobs_bogey/single_couple_front");
	// The frame a joined pair of Jacobs bogeys adds under the coupling, on top
	// of their single axles, for a one and a two block gap
	public static final PartialModel JACOBS_BOGEY_FRAME = block("jacobs_bogey/frame");
	public static final PartialModel JACOBS_BOGEY_FRAME_WIDE = block("jacobs_bogey/frame_wide");
	public static final PartialModel JACOBS_BOGEY_WHEELS = block("jacobs_bogey/wheels");
	public static final Map<Direction, PartialModel> WOODEN_GIRDER_BRACKETS = new EnumMap<>(Direction.class);
	static {
		for (Direction d : Iterate.horizontalDirections)
			WOODEN_GIRDER_BRACKETS.put(d, block("catenary/arms/bracket_" + d.getSerializedName()));
	}
	public static final PartialModel CATENARY_GENERATOR_COGWHEELS = block("catenary/cogwheels");
	// The moving parts of a pantograph, see Pantograph for where they pivot
	public static final PartialModel PANTOGRAPH_LOWER_ARM = block("catenary/pantograph_lower_arm");
	public static final PartialModel PANTOGRAPH_MIDDLE = block("catenary/pantograph_middle");
	public static final PartialModel PANTOGRAPH_UPPER_ARM = block("catenary/pantograph_upper_arm");
	public static final PartialModel PANTOGRAPH_HEAD = block("catenary/pantograph_head");
	// The head in parts, for heads wider than a block: the strips stretch, and the horns and
	// the two halves of the frame under them move out
	public static final PartialModel PANTOGRAPH_HEAD_FRAME_LEFT = block("catenary/pantograph_head_frame_left");
	public static final PartialModel PANTOGRAPH_HEAD_FRAME_RIGHT = block("catenary/pantograph_head_frame_right");
	public static final PartialModel PANTOGRAPH_HEAD_STRIPS = block("catenary/pantograph_head_strips");
	public static final PartialModel PANTOGRAPH_HEAD_HORN_LEFT = block("catenary/pantograph_head_horn_left");
	public static final PartialModel PANTOGRAPH_HEAD_HORN_RIGHT = block("catenary/pantograph_head_horn_right");
	public static final PartialModel WOODEN_PANTOGRAPH_LOWER_ARM = block("catenary/wooden_pantograph_lower_arm");
	public static final PartialModel WOODEN_PANTOGRAPH_MIDDLE = block("catenary/wooden_pantograph_middle");
	public static final PartialModel WOODEN_PANTOGRAPH_UPPER_ARM = block("catenary/wooden_pantograph_upper_arm");
	public static final PartialModel WOODEN_PANTOGRAPH_HEAD = block("catenary/wooden_pantograph_head");
	public static final PartialModel WOODEN_PANTOGRAPH_HEAD_FRAME_LEFT = block("catenary/wooden_pantograph_head_frame_left");
	public static final PartialModel WOODEN_PANTOGRAPH_HEAD_FRAME_RIGHT = block("catenary/wooden_pantograph_head_frame_right");
	public static final PartialModel WOODEN_PANTOGRAPH_HEAD_STRIPS = block("catenary/wooden_pantograph_head_strips");
	public static final PartialModel WOODEN_PANTOGRAPH_HEAD_HORN_LEFT = block("catenary/wooden_pantograph_head_horn_left");
	public static final PartialModel WOODEN_PANTOGRAPH_HEAD_HORN_RIGHT = block("catenary/wooden_pantograph_head_horn_right");

	/** The Turntable Bearing's top, which turns with it. */
	public static final PartialModel TURNTABLE_TOP = block("turntable/top");

    static {
        putTrainStep("train_step_andesite");
        putTrainStep("train_step_brass");
        putTrainStep("train_step_copper");
        putTrainStep("train_step_train");
        putTrainStep("train_step_copycat");
        putTrainSlide("train_slide_andesite");
        putTrainSlide("train_slide_brass");
        putTrainSlide("train_slide_copper");
        putTrainSlide("train_slide_train");
        putTrainSlide("train_slide_copycat");
        putSlidingWindow("glass");
        putSlidingWindow("andesite");
        putSlidingWindow("brass");
        putSlidingWindow("copper");
        putSlidingWindow("train");
        putSlidingWindow("copycat");
        for (String type : new String[] { "glass", "andesite", "brass", "copper", "train", "copycat" })
            for (String face : new String[] { "up", "down", "north", "east", "south", "west" })
                SLIDING_HATCH.put(type + "_" + face, block("sliding_hatches/" + type + "_" + face));
        if (AllBlocks.COPYCAT_DOORS)
            putCopycatDoors();
    }

    private static void putCopycatDoors() {
        for (String door : new String[] { "copycat_door", "copycat_folding_door" })
            for (String half : new String[] { "bottom", "top" })
                COPYCAT_DOOR_HALVES.put(door + "_" + half, block(door + "/block_" + half));
        for (String side : new String[] { "left", "right" })
            for (String half : new String[] { "bottom", "top" })
                COPYCAT_DOOR_FOLDS.put("copycat_folding_door_" + side + "_" + half,
                        block("copycat_folding_door/fold_" + side + "_" + half));
    }

    // Keyed by block id; each partial bundles all variants, see CTPartialModels
    private static void putTrainStep(String path) {
        ResourceLocation key = CreateTrainParts.asResource(path);
        TRAIN_STEP.put(key, block(path + "/partial/steps"));
        TRAIN_STEP_SLIDE.put(key, block(path + "/partial/slide"));
        TRAIN_STEP_PIVOT.put(key, block(path + "/partial/pivot"));
        TRAIN_STEP_MOVE.put(key, block(path + "/partial/move"));
        TRAIN_STEP_FLAP.put(key, block(path + "/partial/flap"));
    }

    private static void putTrainSlide(String path) {
        ResourceLocation key = CreateTrainParts.asResource(path);
        TRAIN_SLIDE.put(key, block(path + "/partial/slide"));
        TRAIN_SLIDE_TOP.put(key, block(path + "/partial/top"));
        TRAIN_SLIDE_CENTRE.put(key, block(path + "/partial/centre"));
        TRAIN_SLIDE_BOTTOM.put(key, block(path + "/partial/bottom"));
    }

    private static void putSlidingWindow(String type) {
        SLIDING_WINDOW.put(CreateTrainParts.asResource("sliding_windows/" + type + "_main"), block("sliding_windows/" + type + "_main"));
        SLIDING_WINDOW_UP.put(CreateTrainParts.asResource("sliding_windows/" + type + "_up"), block("sliding_windows/" + type + "_up"));
        SLIDING_WINDOW_RIGHT.put(CreateTrainParts.asResource("sliding_windows/" + type + "_right"), block("sliding_windows/" + type + "_right"));
        SLIDING_WINDOW_DOWN.put(CreateTrainParts.asResource("sliding_windows/" + type + "_down"), block("sliding_windows/" + type + "_down"));
        SLIDING_WINDOW_LEFT.put(CreateTrainParts.asResource("sliding_windows/" + type + "_left"), block("sliding_windows/" + type + "_left"));
        SLIDING_WINDOW_BACK.put(CreateTrainParts.asResource("sliding_windows/" + type + "_back"), block("sliding_windows/" + type + "_back"));
    }



    private static PartialModel block(String path) {
        return PartialModel.of(CreateTrainParts.asResource("block/" + path));
    }

    public static void init() {
        //
    }
}
