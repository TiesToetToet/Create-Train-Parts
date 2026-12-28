package com.tiestoettoet.create_train_parts.content.trains.turntable;

import static com.simibubi.create.foundation.data.TagGen.pickaxeOnly;

import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.data.SharedProperties;
import com.tiestoettoet.create_train_parts.CreateTrainParts;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/** The track turntable, which turns a piece of track and the train on it. */
public class TrackTurntableFeature {

	private static final CreateRegistrate REGISTRATE = CreateTrainParts.registrate();

	/** Stress per rpm it puts on its shaft. */
	public static final double IMPACT = 4;

	private static final ResourceLocation CREATE_BEARING_ITEM = ResourceLocation.fromNamespaceAndPath("create", "item/mechanical_bearing");
	private static final ResourceLocation CREATE_BEARING = ResourceLocation.fromNamespaceAndPath("create", "block/mechanical_bearing");

	public static final BlockEntry<TrackTurntableBlock> TRACK_TURNTABLE = REGISTRATE
		.block("track_turntable", TrackTurntableBlock::new)
		.initialProperties(SharedProperties::stone)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY)
			.noOcclusion()
			.sound(SoundType.NETHERITE_BLOCK))
		// Create's turntable for now, until it has a model of its own
		.blockstate((c, p) -> p.simpleBlock(c.get(), new ModelFile.UncheckedModelFile(CREATE_BEARING)))
		.transform(pickaxeOnly())
		.onRegister(block -> BlockStressValues.IMPACTS.register(block, () -> IMPACT))
		.lang("Turntable Bearing")
		.item()
		.model((c, p) -> p.getBuilder(c.getName()).parent(new ModelFile.UncheckedModelFile(CREATE_BEARING_ITEM)))
		.build()
		.register();

	public static final BlockEntityEntry<TrackTurntableBlockEntity> TURNTABLE_ENTITY = REGISTRATE
		.blockEntity("track_turntable", TrackTurntableBlockEntity::new)
		.validBlocks(TRACK_TURNTABLE)
		.renderer(() -> TrackTurntableRenderer::new)
		.register();

	/** Loads the class, which registers everything above. */
	public static void register() {}

}
