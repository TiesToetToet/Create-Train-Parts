package com.tiestoettoet.create_train_parts.content.trains.accumulator;

import static com.simibubi.create.api.behaviour.movement.MovementBehaviour.movementBehaviour;
import static com.simibubi.create.foundation.data.TagGen.pickaxeOnly;

import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.data.SharedProperties;
import com.tiestoettoet.create_train_parts.CreateTrainParts;
import com.tterrag.registrate.providers.RegistrateBlockstateProvider;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.world.level.block.SoundType;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** The train accumulator: a battery that lets a train drive away from the wire. */
public class AccumulatorFeature {

	private static final CreateRegistrate REGISTRATE = CreateTrainParts.registrate();

	public static final BlockEntry<TrainAccumulatorBlock> TRAIN_ACCUMULATOR = REGISTRATE
		.block("train_accumulator", TrainAccumulatorBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_ORANGE)
			.noOcclusion()
			.sound(SoundType.NETHERITE_BLOCK))
		.blockstate((c, p) -> p.horizontalBlock(c.get(), state -> {
			boolean up = state.getValue(TrainAccumulatorBlock.UP);
			boolean down = state.getValue(TrainAccumulatorBlock.DOWN);
			String part = up && down ? "middle" : up ? "bottom" : down ? "top" : "single";
			return model(p, part);
		}))
		.transform(pickaxeOnly())
		.onRegister(movementBehaviour(new TrainAccumulatorMovementBehaviour()))
		.lang("Train Accumulator")
		.item()
		.model((c, p) -> p.withExistingParent(c.getName(), p.modLoc("block/train_accumulator_single")))
		.build()
		.register();

	public static final BlockEntityEntry<TrainAccumulatorBlockEntity> ACCUMULATOR_ENTITY = REGISTRATE
		.blockEntity("train_accumulator", TrainAccumulatorBlockEntity::new)
		.validBlocks(TRAIN_ACCUMULATOR)
		.renderer(() -> TrainAccumulatorRenderer::new)
		.register();

	/**
	 * Wraps a hand-made model from models/block/accumulator with the cutout
	 * render type its windows need, so re-exporting from Blockbench keeps it.
	 */
	private static ModelFile model(RegistrateBlockstateProvider p, String part) {
		return p.models().withExistingParent("block/train_accumulator_" + part, p.modLoc("block/accumulator/block_" + part))
			.renderType("cutout");
	}

	/** Loads the class, which registers everything above. */
	public static void register() {}

	public static void registerCapabilities(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ACCUMULATOR_ENTITY.get(), (be, side) -> be.stackEnergy);
	}

}
