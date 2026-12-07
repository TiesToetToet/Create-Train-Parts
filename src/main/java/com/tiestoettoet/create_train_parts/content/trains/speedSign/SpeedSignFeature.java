package com.tiestoettoet.create_train_parts.content.trains.speedSign;

import static com.simibubi.create.foundation.data.TagGen.pickaxeOnly;

import com.simibubi.create.content.trains.track.TrackTargetingBlockItem;
import com.simibubi.create.foundation.data.AssetLookup;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.data.SharedProperties;
import com.tiestoettoet.create_train_parts.CreateTrainParts;
import com.tterrag.registrate.providers.ProviderType;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/**
 * Speed signs and sign poles. Not finished, so switched off: nothing here is
 * registered and the blocks cannot be obtained, not even with /give.
 *
 * To switch it back on:
 * 1. set ENABLED to true,
 * 2. add "TrainMixin" and "NavigationMixin" back to create_train_parts.mixins.json,
 * 3. run runData.
 */
public class SpeedSignFeature {

	/** Read as a constant, so this class is never loaded while it is false. */
	public static final boolean ENABLED = false;

	private static final CreateRegistrate REGISTRATE = CreateTrainParts.registrate();

	public static final BlockEntry<SignPoleBlock> SIGN_POLE = REGISTRATE.block("sign_pole", SignPoleBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY)
			.noOcclusion()
			.sound(SoundType.NETHERITE_BLOCK))
		.blockstate((c, p) -> p.simpleBlock(c.get(), AssetLookup.partialBaseModel(c, p)))
		.transform(pickaxeOnly())
		.lang("Sign Pole")
		.item()
		.model((c, p) -> p.withExistingParent(c.getName(), p.modLoc("block/sign_pole/block")))
		.build()
		.register();

	public static final BlockEntry<SpeedSignBlock> SPEED_SIGN = REGISTRATE.block("speed_sign", SpeedSignBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY)
			.noOcclusion()
			.sound(SoundType.NETHERITE_BLOCK))
		.blockstate((c, p) -> p.horizontalBlock(c.get(), state -> p.models()
			.getExistingFile(p.modLoc("block/speed_sign/" + state.getValue(SpeedSignBlock.MOUNT).getSerializedName()))))
		.transform(pickaxeOnly())
		.lang("Speed Sign")
		.item(TrackTargetingBlockItem.ofType(AllEdgePointTypes.SPEED_SIGN))
		.model((c, p) -> p.withExistingParent(c.getName(), p.modLoc("block/speed_sign/item")))
		.build()
		.register();

	public static final BlockEntityEntry<SpeedSignBlockEntity> SPEED_SIGN_ENTITY = REGISTRATE
		.blockEntity("speed_sign", SpeedSignBlockEntity::new)
		.validBlocks(SPEED_SIGN)
		.renderer(() -> SpeedSignRenderer::new)
		.register();

	/** Call only when ENABLED. Loading this class registers everything above. */
	public static void register() {
		AllEdgePointTypes.register();
		REGISTRATE.addDataGenerator(ProviderType.LANG, lang -> {
			lang.add("create_train_parts.speed_sign.limit", "Speed Limit");
			lang.add("create_train_parts.speed_sign.value", "%1$s kb/h");
			lang.add("create_train_parts.speed_sign.none", "End of limit");
			lang.add("create_train_parts.speed_sign.entered", "Speed limit: %1$s kb/h");
			lang.add("create_train_parts.speed_sign.lifted", "Speed limit lifted");
			lang.add("block.create_train_parts.speed_sign.tooltip.summary",
				"Sets a _speed limit_ in kilo-blocks per hour for _Trains_ passing in the direction of the arrow. "
					+ "Click a _Track_ first, then place the sign nearby, on its own or against a _Sign Pole_. "
					+ "Turn the limit down to _End of limit_ to lift it again.");
			lang.add("block.create_train_parts.sign_pole.tooltip.summary",
				"A thin pole that _Speed Signs_ can hang from, behind or beside the sign.");
		});
	}

}
