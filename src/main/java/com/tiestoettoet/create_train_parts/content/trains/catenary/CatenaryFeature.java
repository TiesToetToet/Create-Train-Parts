package com.tiestoettoet.create_train_parts.content.trains.catenary;

import static com.simibubi.create.api.behaviour.movement.MovementBehaviour.movementBehaviour;
import static com.simibubi.create.foundation.data.TagGen.axeOrPickaxe;
import static com.simibubi.create.foundation.data.TagGen.pickaxeOnly;

import java.util.function.Function;

import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.foundation.data.AssetLookup;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.data.SharedProperties;
import com.simibubi.create.foundation.item.render.SimpleCustomRenderer;
import com.tiestoettoet.create_train_parts.CreateTrainParts;
import com.tiestoettoet.create_train_parts.compat.createaddition.CreateAdditionCompat;
import com.tterrag.registrate.util.entry.BlockEntityEntry;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import com.tterrag.registrate.util.entry.BlockEntry;
import net.neoforged.neoforge.client.model.generators.ItemModelBuilder;
import net.minecraft.world.level.block.state.BlockState;
import com.tterrag.registrate.providers.RegistrateBlockstateProvider;
import com.tterrag.registrate.util.entry.ItemEntry;

import com.simibubi.create.content.decoration.girder.GirderBlock;

import net.createmod.catnip.data.Iterate;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.MultiPartBlockStateBuilder;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.minecraft.world.level.material.MapColor;

/** Overhead wires: connectors that hang from girders, the generator that powers them and the pantograph that picks it up. */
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
		.blockstate((c, p) -> connectorBlockstate(c.get(), p, "metal"))
		.transform(pickaxeOnly())
		.lang("Modern Catenary Connector")
		.item()
		.model((c, p) -> connectorItem(p.withExistingParent(c.getName(), p.modLoc("block/connector/metal"))))
		.build()
		.register();

	public static final BlockEntry<CatenaryConnectorBlock> WOODEN_CATENARY_CONNECTOR = REGISTRATE
		.block("wooden_catenary_connector", CatenaryConnectorBlock::new)
		.initialProperties(SharedProperties::wooden)
		.properties(p -> p.mapColor(MapColor.WOOD)
			.noOcclusion()
			.sound(SoundType.WOOD))
		.blockstate((c, p) -> connectorBlockstate(c.get(), p, "wooden"))
		.transform(axeOrPickaxe())
		.lang("Wooden Catenary Connector")
		.item()
		.model((c, p) -> connectorItem(p.withExistingParent(c.getName(), p.modLoc("block/connector/wooden"))))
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

	public static final BlockEntry<PantographBlock> PANTOGRAPH = REGISTRATE
		.block("modern_pantograph", PantographBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY)
			.noOcclusion()
			.sound(SoundType.NETHERITE_BLOCK))
		.blockstate((c, p) -> p.horizontalBlock(c.get(), p.models()
			.getExistingFile(p.modLoc("block/catenary/pantograph_base"))))
		.transform(pickaxeOnly())
		.onRegister(movementBehaviour(new PantographMovementBehaviour()))
		.lang("Modern Pantograph")
		.item()
		.model((c, p) -> p.withExistingParent(c.getName(), p.modLoc("block/catenary/pantograph_item")))
		.clientExtension(() -> () -> SimpleCustomRenderer.create(CatenaryFeature.PANTOGRAPH.asItem(),
			new PantographItemRenderer()))
		.build()
		.register();

	public static final BlockEntry<PantographBlock> WOODEN_PANTOGRAPH = REGISTRATE
		.block("wooden_pantograph", p -> new PantographBlock(p, true))
		.initialProperties(SharedProperties::wooden)
		.properties(p -> p.mapColor(MapColor.WOOD)
			.noOcclusion()
			.sound(SoundType.WOOD))
		.blockstate((c, p) -> p.horizontalBlock(c.get(), p.models()
			.getExistingFile(p.modLoc("block/catenary/wooden_pantograph_base"))))
		.transform(axeOrPickaxe())
		.onRegister(movementBehaviour(new PantographMovementBehaviour()))
		.lang("Wooden Pantograph")
		.item()
		.model((c, p) -> p.withExistingParent(c.getName(), p.modLoc("block/catenary/wooden_pantograph_item")))
		.clientExtension(() -> () -> SimpleCustomRenderer.create(CatenaryFeature.WOODEN_PANTOGRAPH.asItem(),
			new PantographItemRenderer()))
		.build()
		.register();

	/** Made like Create's metal girder: a multipart blockstate over the same properties. */
	public static final BlockEntry<WoodenGirderBlock> WOODEN_GIRDER = REGISTRATE
		.block("wooden_girder", WoodenGirderBlock::new)
		.initialProperties(SharedProperties::wooden)
		.properties(p -> p.mapColor(MapColor.WOOD)
			.sound(SoundType.WOOD))
		.transform(axeOrPickaxe())
		.blockstate((c, p) -> {
			MultiPartBlockStateBuilder builder = p.getMultipartBuilder(c.get());
			Function<String, ModelFile> model = name -> p.models()
				.getExistingFile(p.modLoc("block/catenary/arms/block_" + name));
			builder.part().modelFile(model.apply("pole")).addModel()
				.condition(GirderBlock.X, false).condition(GirderBlock.Z, false).end();
			builder.part().modelFile(model.apply("x")).addModel()
				.condition(GirderBlock.X, true).end();
			builder.part().modelFile(model.apply("z")).addModel()
				.condition(GirderBlock.Z, true).end();
			for (boolean x : Iterate.trueAndFalse) {
				builder.part().modelFile(model.apply("top")).addModel()
					.condition(GirderBlock.TOP, true).condition(GirderBlock.X, x).condition(GirderBlock.Z, !x).end();
				builder.part().modelFile(model.apply("bottom")).addModel()
					.condition(GirderBlock.BOTTOM, true).condition(GirderBlock.X, x).condition(GirderBlock.Z, !x).end();
			}
			builder.part().modelFile(model.apply("cross")).addModel()
				.condition(GirderBlock.X, true).condition(GirderBlock.Z, true).end();
		})
		.onRegister(CreateRegistrate.blockModel(() -> WoodenGirderModel::new))
		.lang("Wooden Girder")
		.item()
		.model((c, p) -> p.withExistingParent(c.getName(), p.modLoc("block/catenary/arms/item")))
		.build()
		.register();

	public static final ItemEntry<CatenaryWireItem> CATENARY_WIRE = REGISTRATE
		.item("catenary_wire", CatenaryWireItem::catenary)
		.lang("Catenary Wire")
		.register();

	/** Links generators and connectors with a plain cable that carries power, but no contact wire. */
	public static final ItemEntry<CatenaryWireItem> POWER_CABLE = REGISTRATE
		.item("power_cable", CatenaryWireItem::cable)
		.lang("Power Cable")
		.register();

	public static final BlockEntityEntry<CatenaryConnectorBlockEntity> CONNECTOR_ENTITY = REGISTRATE
		.blockEntity("catenary_connector", CreateAdditionCompat::connector)
		.validBlocks(CATENARY_CONNECTOR, WOODEN_CATENARY_CONNECTOR)
		.renderer(() -> CatenaryConnectorRenderer::new)
		.register();

	public static final BlockEntityEntry<CatenaryGeneratorBlockEntity> GENERATOR_ENTITY = REGISTRATE
		.blockEntity("catenary_generator", CreateAdditionCompat::generator)
		.validBlocks(CATENARY_GENERATOR)
		.renderer(() -> CatenaryGeneratorRenderer::new)
		.register();

	public static final BlockEntityEntry<PantographBlockEntity> PANTOGRAPH_ENTITY = REGISTRATE
		.blockEntity("pantograph", PantographBlockEntity::new)
		.validBlocks(PANTOGRAPH, WOODEN_PANTOGRAPH)
		.renderer(() -> PantographRenderer::new)
		.register();

	/**
	 * A connector's blockstate: for each state, the post or the hook, and the
	 * brace under a post on a girder, turned the same way.
	 */
	private static void connectorBlockstate(CatenaryConnectorBlock block, RegistrateBlockstateProvider p, String material) {
		MultiPartBlockStateBuilder builder = p.getMultipartBuilder(block);
		ModelFile brace = p.models().getExistingFile(p.modLoc("block/connector/" + material + "_brace"));
		for (BlockState state : block.getStateDefinition().getPossibleStates()) {
			int[] rotation = CatenaryConnectorBlock.modelRotation(state);
			ModelFile model = p.models().getExistingFile(p.modLoc("block/connector/" + material
				+ CatenaryConnectorBlock.modelSuffix(state)));
			part(builder, state, model, rotation);
			if (CatenaryConnectorBlock.braced(state))
				part(builder, state, brace, rotation);
		}
	}

	private static void part(MultiPartBlockStateBuilder builder, BlockState state, ModelFile model, int[] rotation) {
		builder.part().modelFile(model).rotationX(rotation[0]).rotationY(rotation[1]).addModel()
			.condition(CatenaryConnectorBlock.FACING, state.getValue(CatenaryConnectorBlock.FACING))
			.condition(CatenaryConnectorBlock.GIRDER, state.getValue(CatenaryConnectorBlock.GIRDER))
			.condition(CatenaryConnectorBlock.AXIS, state.getValue(CatenaryConnectorBlock.AXIS))
			.condition(CatenaryConnectorBlock.HOOK, state.getValue(CatenaryConnectorBlock.HOOK))
			.end();
	}

	/**
	 * Display for a connector item: the standing connector is a small post at
	 * the bottom of the block, so it is lifted to the middle and shown larger.
	 */
	private static ItemModelBuilder connectorItem(ItemModelBuilder model) {
		return model.transforms()
			.transform(ItemDisplayContext.GUI).rotation(30, 225, 0).translation(0, 9, 0).scale(2).end()
			.transform(ItemDisplayContext.GROUND).translation(0, 3, 0).scale(.5f).end()
			.transform(ItemDisplayContext.FIXED).translation(0, 5.5f, 0).scale(1).end()
			.transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(75, 45, 0).translation(0, 2.5f, 0).scale(.75f).end()
			.transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND).rotation(75, 45, 0).translation(0, 2.5f, 0).scale(.75f).end()
			.transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(0, 45, 0).translation(0, 4, 0).scale(.8f).end()
			.transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND).rotation(0, 225, 0).translation(0, 4, 0).scale(.8f).end()
			.end();
	}

	/** Loads the class, which registers everything above. */
	public static void register() {}

	/** Generators and connectors take energy (FE) from other mods; generators also give it out. */
	public static void registerCapabilities(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, CONNECTOR_ENTITY.get(), (be, side) -> be.energy);
		event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, GENERATOR_ENTITY.get(), (be, side) -> be.energy);
	}

}
