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

	/** Its own models and textures, in block/turntable: the clockwork bearing's to start from. */
	private static final ResourceLocation MODEL = CreateTrainParts.asResource("block/turntable/block");
	private static final ResourceLocation ITEM_MODEL = CreateTrainParts.asResource("block/turntable/item");

	public static final BlockEntry<TrackTurntableBlock> TRACK_TURNTABLE = REGISTRATE
		.block("track_turntable", TrackTurntableBlock::new)
		.initialProperties(SharedProperties::stone)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY)
			.noOcclusion()
			.sound(SoundType.NETHERITE_BLOCK))
		.blockstate((c, p) -> p.simpleBlock(c.get(), new ModelFile.UncheckedModelFile(MODEL)))
		.transform(pickaxeOnly())
		.onRegister(block -> BlockStressValues.IMPACTS.register(block, () -> IMPACT))
		.lang("Turntable Bearing")
		.item()
		.model((c, p) -> p.getBuilder(c.getName()).parent(new ModelFile.UncheckedModelFile(ITEM_MODEL)))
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
