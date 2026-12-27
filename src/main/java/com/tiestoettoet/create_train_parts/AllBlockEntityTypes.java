package com.tiestoettoet.create_train_parts;

import com.simibubi.create.content.trains.bogey.BogeyBlockEntityRenderer;
import com.simibubi.create.content.trains.bogey.BogeyBlockEntityVisual;
import com.simibubi.create.content.trains.bogey.StandardBogeyBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.ShaftRenderer;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tiestoettoet.create_train_parts.content.decoration.slidingDoor.CopycatSlidingDoorBlockEntity;
import com.tiestoettoet.create_train_parts.content.decoration.slidingHatch.SlidingHatchBlockEntity;
import com.tiestoettoet.create_train_parts.content.decoration.slidingWindow.SlidingWindowBlockEntity;
import com.tiestoettoet.create_train_parts.content.decoration.trainSlide.TrainSlideBlockEntity;
import com.tiestoettoet.create_train_parts.content.decoration.trainStep.TrainStepBlockEntity;
import com.tiestoettoet.create_train_parts.content.trains.bellow.BellowBlockEntity;
import com.tiestoettoet.create_train_parts.content.trains.crossing.*;
import com.tterrag.registrate.util.entry.BlockEntityEntry;

public class AllBlockEntityTypes {
    private static final CreateRegistrate REGISTRATE = CreateTrainParts.registrate();

    public static final BlockEntityEntry<TrainStepBlockEntity> TRAIN_STEP =
            REGISTRATE.blockEntity("train_step", TrainStepBlockEntity::new)
                    .renderer(() -> AllBlockEntityRenderers::trainStepRenderer)
                    .validBlocks(AllBlocks.TRAIN_STEP_ANDESITE, AllBlocks.TRAIN_STEP_BRASS, AllBlocks.TRAIN_STEP_COPPER,
                                 AllBlocks.TRAIN_STEP_TRAIN, AllBlocks.TRAIN_STEP_COPYCAT)
                    .register();

    public static final BlockEntityEntry<TrainSlideBlockEntity> TRAIN_SLIDE =
        REGISTRATE.blockEntity("train_slide", TrainSlideBlockEntity::new)
            .renderer(() -> AllBlockEntityRenderers::trainSlideRenderer)
            .validBlocks(AllBlocks.TRAIN_SLIDE_ANDESITE, AllBlocks.TRAIN_SLIDE_BRASS, AllBlocks.TRAIN_SLIDE_COPPER, AllBlocks.TRAIN_SLIDE_TRAIN,
                AllBlocks.TRAIN_SLIDE_COPYCAT)
            .register();

    public static final BlockEntityEntry<SlidingWindowBlockEntity> SLIDING_WINDOW =
            REGISTRATE.blockEntity("sliding_window", SlidingWindowBlockEntity::new)
                    .renderer(() -> AllBlockEntityRenderers::slidingWindowRenderer)
                    .validBlocks(AllBlocks.GLASS_SLIDING_WINDOW, AllBlocks.ANDESITE_SLIDING_WINDOW, AllBlocks.BRASS_SLIDING_WINDOW, AllBlocks.COPPER_SLIDING_WINDOW, AllBlocks.TRAIN_SLIDING_WINDOW,
                            AllBlocks.COPYCAT_SLIDING_WINDOW)
                    .register();

	public static final BlockEntityEntry<SlidingHatchBlockEntity> SLIDING_HATCH = REGISTRATE
					.blockEntity("sliding_hatch", SlidingHatchBlockEntity::new)
					.renderer(() -> AllBlockEntityRenderers::slidingHatchRenderer)
					.validBlocks(AllBlocks.GLASS_SLIDING_HATCH, AllBlocks.ANDESITE_SLIDING_HATCH,
									AllBlocks.BRASS_SLIDING_HATCH, AllBlocks.COPPER_SLIDING_HATCH,
									AllBlocks.TRAIN_SLIDING_HATCH, AllBlocks.COPYCAT_SLIDING_HATCH)
					.register();

	public static final BlockEntityEntry<CopycatSlidingDoorBlockEntity> COPYCAT_SLIDING_DOOR = !AllBlocks.COPYCAT_DOORS ? null : REGISTRATE
					.blockEntity("copycat_sliding_door", CopycatSlidingDoorBlockEntity::new)
					.renderer(() -> AllBlockEntityRenderers::copycatSlidingDoorRenderer)
					.validBlocks(AllBlocks.COPYCAT_DOOR, AllBlocks.COPYCAT_FOLDING_DOOR)
					.register();


    public static final BlockEntityEntry<CrossingBlockEntity> CROSSING =
            REGISTRATE.blockEntity("crossing", CrossingBlockEntity::new)
//                    .visual(() -> CrossingVisual::new, false)
                    .validBlocks(AllBlocks.CROSSING)
                    .renderer(() -> AllBlockEntityRenderers::crossingRenderer)
                    .register();

	public static final BlockEntityEntry<ArmExtenderBlockEntity> ARM_EXTENDER =
            REGISTRATE.blockEntity("arm_extender", ArmExtenderBlockEntity::new)
                    .validBlocks(AllBlocks.ARM_EXTENDER)
                    .renderer(() -> AllBlockEntityRenderers::armExtenderRenderer)
                    .register();

    public static final BlockEntityEntry<KineticBlockEntity> POLE = REGISTRATE
            .blockEntity("pole", KineticBlockEntity::new)
            .visual(() -> SingleAxisRotatingVisual::shaft, false)
            .validBlocks(AllBlocks.POLE)
            .renderer(() -> ShaftRenderer::new)
            .register();

	public static final BlockEntityEntry<StandardBogeyBlockEntity> JACOBS_BOGEY = REGISTRATE
					.blockEntity("jacobs_bogey", StandardBogeyBlockEntity::new)
					.visual(() -> BogeyBlockEntityVisual::new, false)
					.renderer(() -> BogeyBlockEntityRenderer::new)
					.validBlocks(AllBlocks.JACOBS_BOGEY)
					.register();

	public static final BlockEntityEntry<BellowBlockEntity> BELLOW = REGISTRATE
					.blockEntity("bellow", BellowBlockEntity::new)
					.validBlocks(AllBlocks.BELLOW_1X2, AllBlocks.BELLOW_2X2, AllBlocks.BELLOW_2X3,
									AllBlocks.BELLOW_3X2, AllBlocks.BELLOW_3X3)
					.renderer(() -> AllBlockEntityRenderers::bellowRenderer)
					.register();

	public static void register() {

    }
}
