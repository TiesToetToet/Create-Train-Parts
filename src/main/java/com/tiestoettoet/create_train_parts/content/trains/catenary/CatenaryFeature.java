package com.tiestoettoet.create_train_parts.content.trains.catenary;

import static com.simibubi.create.foundation.data.TagGen.pickaxeOnly;


import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.foundation.data.AssetLookup;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.data.SharedProperties;
import com.tiestoettoet.create_train_parts.CreateTrainParts;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;


import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.minecraft.world.level.material.MapColor;

/** Overhead wires: connectors that hang from girders, the generator that powers them. */
public class CatenaryFeature {

	private static final CreateRegistrate REGISTRATE = CreateTrainParts.registrate();

	/** Stress per rpm the generator puts on its shaft. */
	public static final double GENERATOR_IMPACT = 8;

	public static final BlockEntry<CatenaryConnectorBlock> CATENARY_CONNECTOR = REGISTRATE
		.block("modern_catenary_connector", CatenaryConnectorBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY)
			.noOcclusion()
			.sound(SoundType.NETHERITE_BLOCK))
		.blockstate((c, p) -> p.getVariantBuilder(c.get())
			.forAllStates(state -> ConfiguredModel.builder()
				.modelFile(p.models().getExistingFile(p.modLoc("block/catenary/connector")))
				.rotationY(state.getValue(CatenaryConnectorBlock.AXIS) == Axis.X ? 0 : 90)
				.build()))
		.transform(pickaxeOnly())
		.lang("Modern Catenary Connector")
		.item()
		.model((c, p) -> p.withExistingParent(c.getName(), p.modLoc("block/catenary/connector")))
		.build()
		.register();

	public static final BlockEntry<CatenaryGeneratorBlock> CATENARY_GENERATOR = REGISTRATE
		.block("catenary_generator", CatenaryGeneratorBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.TERRACOTTA_YELLOW)
			.noOcclusion()
			.sound(SoundType.NETHERITE_BLOCK))
		.blockstate((c, p) -> p.horizontalBlock(c.get(), p.models()
			.getExistingFile(p.modLoc("block/catenary/generator"))))
		.transform(pickaxeOnly())
		.onRegister(block -> BlockStressValues.IMPACTS.register(block, () -> GENERATOR_IMPACT))
		.lang("Catenary Generator")
		.item()
		.model((c, p) -> p.withExistingParent(c.getName(), p.modLoc("block/catenary/generator")))
		.build()
		.register();

	public static final ItemEntry<CatenaryWireItem> CATENARY_WIRE = REGISTRATE
		.item("catenary_wire", CatenaryWireItem::new)
		.lang("Catenary Wire")
		.register();

	public static final BlockEntityEntry<CatenaryConnectorBlockEntity> CONNECTOR_ENTITY = REGISTRATE
		.blockEntity("catenary_connector", CatenaryConnectorBlockEntity::new)
		.validBlocks(CATENARY_CONNECTOR)
		.renderer(() -> CatenaryConnectorRenderer::new)
		.register();

	public static final BlockEntityEntry<CatenaryGeneratorBlockEntity> GENERATOR_ENTITY = REGISTRATE
		.blockEntity("catenary_generator", CatenaryGeneratorBlockEntity::new)
		.validBlocks(CATENARY_GENERATOR)
		.renderer(() -> CatenaryGeneratorRenderer::new)
		.register();

	/** Loads the class, which registers everything above. */
	public static void register() {}

}
