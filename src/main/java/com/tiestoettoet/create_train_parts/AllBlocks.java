package com.tiestoettoet.create_train_parts;

import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tiestoettoet.create_train_parts.content.decoration.slidingDoor.CopycatSlidingDoorBlock;
import com.tiestoettoet.create_train_parts.content.decoration.slidingHatch.CopycatSlidingHatchBlock;
import com.tiestoettoet.create_train_parts.content.decoration.slidingHatch.SlidingHatchBlock;
import com.tiestoettoet.create_train_parts.content.decoration.slidingWindow.CopycatSlidingWindowBlock;
import com.tiestoettoet.create_train_parts.content.decoration.slidingWindow.SlidingWindowBlock;
import com.tiestoettoet.create_train_parts.content.decoration.trainSlide.CopycatTrainSlideBlock;
import com.tiestoettoet.create_train_parts.content.decoration.trainStep.CopycatTrainStepBlock;
import com.tiestoettoet.create_train_parts.content.decoration.trainSlide.TrainSlideBlock;
import com.tiestoettoet.create_train_parts.content.decoration.trainStep.TrainStepBlock;
import com.tiestoettoet.create_train_parts.content.trains.bellow.BellowBlock;
import com.tiestoettoet.create_train_parts.content.trains.crossing.PoleBlock;
import com.tiestoettoet.create_train_parts.foundation.data.BuilderTransformers;
import com.tiestoettoet.create_train_parts.content.trains.bogey.JacobsBogeyBlock;
import com.tiestoettoet.create_train_parts.content.trains.bellow.BellowMovementBehaviour;
import com.tiestoettoet.create_train_parts.content.trains.crossing.ArmExtenderBlock;
import com.tiestoettoet.create_train_parts.content.trains.crossing.CrossingBlock;
import com.tiestoettoet.create_train_parts.foundation.collision.BellowSize;
import com.tterrag.registrate.util.entry.BlockEntry;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

import static com.simibubi.create.foundation.data.ModelGen.customItemModel;

public class AllBlocks {
        private static final CreateRegistrate REGISTRATE = CreateTrainParts.registrate();

        static {
                REGISTRATE.setCreativeTab(com.tiestoettoet.create_train_parts.AllCreativeModeTabs.BASE_CREATIVE_TAB);
        }
        public static final BlockEntry<TrainStepBlock> TRAIN_STEP_ANDESITE = REGISTRATE
                        .block("train_step_andesite", TrainStepBlock::new)
                        .properties(p -> p.mapColor(MapColor.PODZOL)
                                        .sound(SoundType.STONE))
                        .transform(BuilderTransformers.trainStep("andesite", () -> AllSpriteShifts.TRAIN_STEP_ANDESITE))
                        .register();
        public static final BlockEntry<TrainStepBlock> TRAIN_STEP_BRASS = REGISTRATE
                        .block("train_step_brass", TrainStepBlock::new)
                        .properties(p -> p.mapColor(MapColor.PODZOL)
                                        .sound(SoundType.METAL))
                        .transform(BuilderTransformers.trainStep("brass", () -> AllSpriteShifts.TRAIN_STEP_BRASS))
                        .register();
        public static final BlockEntry<TrainStepBlock> TRAIN_STEP_COPPER = REGISTRATE
                        .block("train_step_copper", TrainStepBlock::new)
                        .properties(p -> p.mapColor(MapColor.PODZOL)
                                        .sound(SoundType.COPPER))
                        .transform(BuilderTransformers.trainStep("copper", () -> AllSpriteShifts.TRAIN_STEP_COPPER))
                        .register();

        public static final BlockEntry<TrainStepBlock> TRAIN_STEP_TRAIN = REGISTRATE
                        .block("train_step_train", TrainStepBlock::new)
                        .properties(p -> p.mapColor(MapColor.PODZOL)
                                        .sound(SoundType.NETHERITE_BLOCK))

                        .transform(BuilderTransformers.trainStep("train",
                                        () -> com.simibubi.create.AllSpriteShifts.RAILWAY_CASING_SIDE,
                                        () -> com.simibubi.create.AllSpriteShifts.RAILWAY_CASING))
                        .register();

        public static final BlockEntry<TrainSlideBlock> TRAIN_SLIDE_ANDESITE = REGISTRATE
                        .block("train_slide_andesite", TrainSlideBlock::new)
                        .properties(p -> p.mapColor(MapColor.PODZOL)
                                        .sound(SoundType.STONE))
                        .transform(BuilderTransformers.trainSlide("andesite",
                                        () -> AllSpriteShifts.TRAIN_STEP_ANDESITE))
                        .register();

        public static final BlockEntry<TrainSlideBlock> TRAIN_SLIDE_BRASS = REGISTRATE
                        .block("train_slide_brass", TrainSlideBlock::new)
                        .properties(p -> p.mapColor(MapColor.PODZOL)
                                        .sound(SoundType.METAL))
                        .transform(BuilderTransformers.trainSlide("brass", () -> AllSpriteShifts.TRAIN_STEP_BRASS))
                        .register();

        public static final BlockEntry<TrainSlideBlock> TRAIN_SLIDE_COPPER = REGISTRATE
                        .block("train_slide_copper", TrainSlideBlock::new)
                        .properties(p -> p.mapColor(MapColor.PODZOL)
                                        .sound(SoundType.COPPER))
                        .transform(BuilderTransformers.trainSlide("copper", () -> AllSpriteShifts.TRAIN_STEP_COPPER))
                        .register();

        public static final BlockEntry<TrainSlideBlock> TRAIN_SLIDE_TRAIN = REGISTRATE
                        .block("train_slide_train", TrainSlideBlock::new)
                        .properties(p -> p.mapColor(MapColor.PODZOL)
                                        .sound(SoundType.NETHERITE_BLOCK))
                        .transform(BuilderTransformers.trainSlide("train",
                                        () -> com.simibubi.create.AllSpriteShifts.RAILWAY_CASING_SIDE,
                                        () -> com.simibubi.create.AllSpriteShifts.RAILWAY_CASING))
                        .register();

        public static final BlockEntry<CopycatTrainStepBlock> TRAIN_STEP_COPYCAT = REGISTRATE
                        .block("train_step_copycat", CopycatTrainStepBlock::new)
                        .transform(BuilderTransformers.copycatTrainStep())
                        .lang("Copycat Train Step")
                        .register();

        public static final BlockEntry<CopycatTrainSlideBlock> TRAIN_SLIDE_COPYCAT = REGISTRATE
                        .block("train_slide_copycat", CopycatTrainSlideBlock::new)
                        .transform(BuilderTransformers.copycatTrainSlide())
                        .lang("Copycat Train Slide")
                        .register();

        public static final BlockEntry<SlidingWindowBlock> GLASS_SLIDING_WINDOW = REGISTRATE
                        .block("glass_sliding_window", SlidingWindowBlock::new)
                        .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE)
                                        .sound(SoundType.GLASS)
                                        .noOcclusion()
                                        .dynamicShape())
                        .transform(BuilderTransformers.slidingWindow("glass",
                                        () -> com.simibubi.create.AllSpriteShifts.FRAMED_GLASS))
                        .register();

        public static final BlockEntry<SlidingWindowBlock> ANDESITE_SLIDING_WINDOW = REGISTRATE
                        .block("andesite_sliding_window", SlidingWindowBlock::new)
                        .properties(p -> p.mapColor(MapColor.STONE)
                                        .sound(SoundType.STONE))
                        .transform(BuilderTransformers.slidingWindow("andesite",
                                        () -> com.simibubi.create.AllSpriteShifts.ANDESITE_CASING))
                        .register();

        public static final BlockEntry<SlidingWindowBlock> BRASS_SLIDING_WINDOW = REGISTRATE
                        .block("brass_sliding_window", SlidingWindowBlock::new)
                        .properties(p -> p.mapColor(MapColor.GOLD)
                                        .sound(SoundType.METAL))
                        .transform(BuilderTransformers.slidingWindow("brass",
                                        () -> com.simibubi.create.AllSpriteShifts.BRASS_CASING))
                        .register();

        public static final BlockEntry<SlidingWindowBlock> COPPER_SLIDING_WINDOW = REGISTRATE
                        .block("copper_sliding_window", SlidingWindowBlock::new)
                        .properties(p -> p.mapColor(MapColor.COLOR_ORANGE)
                                        .sound(SoundType.COPPER))
                        .transform(BuilderTransformers.slidingWindow("copper",
                                        () -> com.simibubi.create.AllSpriteShifts.COPPER_CASING))
                        .register();

        public static final BlockEntry<SlidingWindowBlock> TRAIN_SLIDING_WINDOW = REGISTRATE
                        .block("train_sliding_window", SlidingWindowBlock::new)
                        .properties(p -> p.mapColor(MapColor.COLOR_CYAN)
                                        .sound(SoundType.NETHERITE_BLOCK))
                        .transform(BuilderTransformers.slidingWindow("train",
                                        () -> com.simibubi.create.AllSpriteShifts.RAILWAY_CASING))
                        .register();

        public static final BlockEntry<CopycatSlidingWindowBlock> COPYCAT_SLIDING_WINDOW = REGISTRATE
                        .block("copycat_sliding_window", CopycatSlidingWindowBlock::new)
                        .transform(BuilderTransformers.copycatSlidingWindow())
                        .lang("Copycat Sliding Window")
                        .register();

	public static final BlockEntry<SlidingHatchBlock> GLASS_SLIDING_HATCH = REGISTRATE
					.block("glass_sliding_hatch", SlidingHatchBlock::new)
					.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE)
									.sound(SoundType.GLASS))
					.transform(BuilderTransformers.slidingHatch("glass",
									() -> com.simibubi.create.AllSpriteShifts.FRAMED_GLASS))
					.register();

	public static final BlockEntry<SlidingHatchBlock> ANDESITE_SLIDING_HATCH = REGISTRATE
					.block("andesite_sliding_hatch", SlidingHatchBlock::new)
					.properties(p -> p.mapColor(MapColor.STONE)
									.sound(SoundType.STONE))
					.transform(BuilderTransformers.slidingHatch("andesite",
									() -> com.simibubi.create.AllSpriteShifts.ANDESITE_CASING))
					.register();

	public static final BlockEntry<SlidingHatchBlock> BRASS_SLIDING_HATCH = REGISTRATE
					.block("brass_sliding_hatch", SlidingHatchBlock::new)
					.properties(p -> p.mapColor(MapColor.GOLD)
									.sound(SoundType.METAL))
					.transform(BuilderTransformers.slidingHatch("brass",
									() -> com.simibubi.create.AllSpriteShifts.BRASS_CASING))
					.register();

	public static final BlockEntry<SlidingHatchBlock> COPPER_SLIDING_HATCH = REGISTRATE
					.block("copper_sliding_hatch", SlidingHatchBlock::new)
					.properties(p -> p.mapColor(MapColor.COLOR_ORANGE)
									.sound(SoundType.COPPER))
					.transform(BuilderTransformers.slidingHatch("copper",
									() -> com.simibubi.create.AllSpriteShifts.COPPER_CASING))
					.register();

	public static final BlockEntry<SlidingHatchBlock> TRAIN_SLIDING_HATCH = REGISTRATE
					.block("train_sliding_hatch", SlidingHatchBlock::new)
					.properties(p -> p.mapColor(MapColor.COLOR_CYAN)
									.sound(SoundType.NETHERITE_BLOCK))
					.transform(BuilderTransformers.slidingHatch("train",
									() -> com.simibubi.create.AllSpriteShifts.RAILWAY_CASING))
					.register();

	public static final BlockEntry<CopycatSlidingHatchBlock> COPYCAT_SLIDING_HATCH = REGISTRATE
					.block("copycat_sliding_hatch", CopycatSlidingHatchBlock::new)
					.transform(BuilderTransformers.copycatSlidingHatch())
					.lang("Copycat Sliding Hatch")
					.register();

	/**
	 * Whether the copycat sliding and folding doors are registered. Set this
	 * to false to leave them out of the game while keeping their files.
	 */
	public static final boolean COPYCAT_DOORS = true;

	public static final BlockEntry<CopycatSlidingDoorBlock> COPYCAT_DOOR = !COPYCAT_DOORS ? null : REGISTRATE
					.block("copycat_door", CopycatSlidingDoorBlock::sliding)
					.transform(BuilderTransformers.copycatSlidingDoor())
					.lang("Copycat Sliding Door")
					.register();

	public static final BlockEntry<CopycatSlidingDoorBlock> COPYCAT_FOLDING_DOOR = !COPYCAT_DOORS ? null : REGISTRATE
					.block("copycat_folding_door", CopycatSlidingDoorBlock::folding)
					.transform(BuilderTransformers.copycatSlidingDoor())
					.lang("Copycat Folding Door")
					.register();

	public static final BlockEntry<CrossingBlock> CROSSING = REGISTRATE.block("crossing", CrossingBlock::new)
					.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY)
									.sound(SoundType.NETHERITE_BLOCK))
					.transform(BuilderTransformers.crossing())
					.register();

	public static final BlockEntry<ArmExtenderBlock> ARM_EXTENDER = REGISTRATE
					.block("arm_extender", ArmExtenderBlock::new)
					.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY)
									.sound(SoundType.NETHERITE_BLOCK))
					.transform(BuilderTransformers.armExtender())
					.register();

	public static final BlockEntry<PoleBlock> POLE = REGISTRATE.block("pole", PoleBlock::new)
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY)
			.sound(SoundType.NETHERITE_BLOCK))
		.transform(BuilderTransformers.pole())
		.register();

	public static final BlockEntry<JacobsBogeyBlock> JACOBS_BOGEY = REGISTRATE
					.block("jacobs_bogey", p -> new JacobsBogeyBlock(p, AllBogeySizes.JACOBS))
					.properties(p -> p.mapColor(MapColor.PODZOL))
					.transform(BuilderTransformers.jacobsBogey())
					.lang("Jacobs Bogey")
					.register();

	public static final BlockEntry<BellowBlock> BELLOW_1X2 = bellow(1, 2);
	public static final BlockEntry<BellowBlock> BELLOW_2X2 = bellow(2, 2);
	public static final BlockEntry<BellowBlock> BELLOW_2X3 = bellow(2, 3);
	public static final BlockEntry<BellowBlock> BELLOW_3X2 = bellow(3, 2);
	public static final BlockEntry<BellowBlock> BELLOW_3X3 = bellow(3, 3);

	private static BlockEntry<BellowBlock> bellow(int width, int height) {
		BellowSize size = new BellowSize(width, height);
		return REGISTRATE.block("bellow_" + size.format(), p -> new BellowBlock(p, size))
						.properties(p -> p.mapColor(MapColor.COLOR_BLACK)
										.sound(SoundType.WOOL))
						.transform(BuilderTransformers.bellow(size))
						.lang("Bellow " + size.format())
						.register();
	}

//
//    public static final BlockEntry<TrainStepBlock> TRAIN_STEP_BRASS = REGISTRATE.block("train_step_brass", TrainStepBlock::new)
//            .transform(BuilderTransformers.trainStep("brass", () -> AllSpriteShifts.TRAIN_STEP_BRASS))
//            .properties(p -> p.mapColor(MapColor.TERRACOTTA_BROWN))
//            .lang("Brass Step")
//            .register();
//
//    public static final BlockEntry<TrainStepBlock> TRAIN_STEP_COPPER = REGISTRATE.block("train_step_copper", TrainStepBlock::new)
//            .transform(BuilderTransformers.trainStep("copper", () -> AllSpriteShifts.TRAIN_STEP_COPPER))
//            .properties(p -> p.mapColor(MapColor.TERRACOTTA_LIGHT_GRAY))
//            .lang("Copper Step")
//            .register();

        // public static final BlockEntry<TrainStepBlock> TRAIN_STEP_TRAIN =
        // REGISTRATE.block("train_step_train", TrainStepBlock::new)
        // .transform(BuilderTransformers.trainStep("train", () ->
        // AllSpriteShifts.TRAIN_STEP_SIDE,
        // () -> AllSpriteShifts.TRAIN_STEP_TRAIN))
        // .properties(p -> p.mapColor(MapColor.TERRACOTTA_CYAN)
        // .sound(SoundType.NETHERITE_BLOCK))
        // .lang("Train Step")
        // .register();

        public static void register() {
        }
}
