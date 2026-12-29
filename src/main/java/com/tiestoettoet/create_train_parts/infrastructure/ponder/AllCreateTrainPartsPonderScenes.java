package com.tiestoettoet.create_train_parts.infrastructure.ponder;

import com.tiestoettoet.create_train_parts.AllBlocks;
import com.tiestoettoet.create_train_parts.content.trains.accumulator.AccumulatorFeature;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryFeature;
import com.tiestoettoet.create_train_parts.content.trains.turntable.TrackTurntableFeature;
import com.tiestoettoet.create_train_parts.infrastructure.ponder.scenes.TurntableScenes;
import com.tiestoettoet.create_train_parts.infrastructure.ponder.scenes.AccumulatorScenes;
import com.tiestoettoet.create_train_parts.infrastructure.ponder.scenes.CatenaryScenes;
import com.tiestoettoet.create_train_parts.infrastructure.ponder.scenes.BellowScenes;
import com.tiestoettoet.create_train_parts.infrastructure.ponder.scenes.CrossingScenes;
import com.tiestoettoet.create_train_parts.infrastructure.ponder.scenes.JacobsBogeyScenes;
import com.tiestoettoet.create_train_parts.infrastructure.ponder.scenes.SlidingWindowScenes;
import com.tiestoettoet.create_train_parts.infrastructure.ponder.scenes.TrainStepSlideScenes;
import com.tterrag.registrate.util.entry.ItemProviderEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;

public class AllCreateTrainPartsPonderScenes {
    public static void register(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        PonderSceneRegistrationHelper<ItemProviderEntry<?, ?>> HELPER = helper.withKeyFunction(RegistryEntry::getId);

        HELPER.forComponents(AllBlocks.TRAIN_STEP_ANDESITE, AllBlocks.TRAIN_STEP_BRASS, AllBlocks.TRAIN_STEP_COPPER, AllBlocks.TRAIN_STEP_TRAIN)
                .addStoryBoard("train_step/assembly", TrainStepSlideScenes::assembly)
                .addStoryBoard("train_step/steps", TrainStepSlideScenes::steps);

        HELPER.forComponents(AllBlocks.TRAIN_SLIDE_ANDESITE, AllBlocks.TRAIN_SLIDE_BRASS, AllBlocks.TRAIN_SLIDE_COPPER, AllBlocks.TRAIN_SLIDE_TRAIN)
                .addStoryBoard("train_step/assembly", TrainStepSlideScenes::assembly);

        HELPER.forComponents(AllBlocks.GLASS_SLIDING_WINDOW, AllBlocks.ANDESITE_SLIDING_WINDOW, AllBlocks.BRASS_SLIDING_WINDOW, AllBlocks.COPPER_SLIDING_WINDOW, AllBlocks.TRAIN_SLIDING_WINDOW)
                .addStoryBoard("sliding_window/window", SlidingWindowScenes::modes)
                .addStoryBoard("sliding_window/window_train", SlidingWindowScenes::trainBehaviour);

        HELPER.forComponents(AllBlocks.CROSSING)
                .addStoryBoard("crossing/crossing", CrossingScenes::crossing)
                .addStoryBoard("crossing/crossing_modes", CrossingScenes::modes)
				.addStoryBoard("crossing/crossing_colours", CrossingScenes::colours)
                .addStoryBoard("crossing/railroad_crossing", CrossingScenes::railway_crossing);

		HELPER.forComponents(AllBlocks.ARM_EXTENDER)
			.addStoryBoard("crossing/crossing_colours", CrossingScenes::colours);

		HELPER.forComponents(AllBlocks.BELLOW_1X2, AllBlocks.BELLOW_2X2, AllBlocks.BELLOW_2X3, AllBlocks.BELLOW_3X2, AllBlocks.BELLOW_3X3)
			.addStoryBoard("bellow/bellow", BellowScenes::bellow);

		HELPER.forComponents(AccumulatorFeature.TRAIN_ACCUMULATOR)
			.addStoryBoard("accumulator/accumulator", AccumulatorScenes::accumulator)
			.addStoryBoard("accumulator/accumulator_train", AccumulatorScenes::onTrain);

		HELPER.forComponents(CatenaryFeature.CATENARY_CONNECTOR, CatenaryFeature.WOODEN_CATENARY_CONNECTOR,
				CatenaryFeature.CATENARY_WIRE, CatenaryFeature.POWER_CABLE, CatenaryFeature.CATENARY_GENERATOR)
			.addStoryBoard("catenary/overhead_wire", CatenaryScenes::overheadWire);

		HELPER.forComponents(CatenaryFeature.CATENARY_CONNECTOR, CatenaryFeature.WOODEN_CATENARY_CONNECTOR,
				CatenaryFeature.CATENARY_WIRE, CatenaryFeature.PANTOGRAPH, CatenaryFeature.WOODEN_PANTOGRAPH,
				AccumulatorFeature.TRAIN_ACCUMULATOR)
			.addStoryBoard("catenary/pantograph", CatenaryScenes::pantograph)
			.addStoryBoard("catenary/electric_train", CatenaryScenes::electricTrain);

		HELPER.forComponents(CatenaryFeature.PANTOGRAPH, CatenaryFeature.WOODEN_PANTOGRAPH, AccumulatorFeature.TRAIN_ACCUMULATOR)
			.addStoryBoard("catenary/overhead_wire", CatenaryScenes::overheadWire);

		HELPER.forComponents(TrackTurntableFeature.TRACK_TURNTABLE)
			.addStoryBoard("turntable/turntable_90", TurntableScenes::turntable)
			.addStoryBoard("turntable/turntable_45", TurntableScenes::turntable45);

		// alongside Create's "Assembling Trains", on the Train Station
		helper.forComponents(ResourceLocation.fromNamespaceAndPath("create", "track_station"))
			.addStoryBoard("train/jacobs_bogey", JacobsBogeyScenes::jacobsBogey);

    }

}
