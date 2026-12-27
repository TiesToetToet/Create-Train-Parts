package com.tiestoettoet.create_train_parts.foundation.data;

import com.simibubi.create.content.trains.bogey.StandardBogeyBlock;
import com.simibubi.create.foundation.data.BlockStateGen;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.data.recipe.CommonMetal;
import com.tiestoettoet.create_train_parts.foundation.render.CopycatTrainPartColor;
import com.tiestoettoet.create_train_parts.foundation.render.CopycatTrainPartModel;
import com.tterrag.registrate.util.DataIngredient;
import net.minecraft.data.recipes.RecipeCategory;
import com.simibubi.create.AllTags;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
//import com.simibubi.create.foundation.block.connected.HorizontalCTBehaviour;
import com.simibubi.create.foundation.data.AssetLookup;
import static com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour.interactionBehaviour;

import com.simibubi.create.foundation.data.SharedProperties;
import com.tiestoettoet.create_train_parts.content.contraptions.behaviour.SlideMovingInteraction;
import com.tiestoettoet.create_train_parts.content.contraptions.behaviour.StepMovingInteraction;
import com.tiestoettoet.create_train_parts.content.contraptions.behaviour.WindowMovingInteraction;
import com.tiestoettoet.create_train_parts.content.decoration.SlidingWindowCTBehaviour;
import com.tiestoettoet.create_train_parts.content.decoration.encasing.EncasedCTBehaviour;
import com.tiestoettoet.create_train_parts.content.decoration.slidingHatch.SlidingHatchBlock;
import com.tiestoettoet.create_train_parts.content.decoration.slidingHatch.SlidingHatchCTBehaviour;
import com.tiestoettoet.create_train_parts.content.decoration.slidingHatch.SlidingHatchMovementBehaviour;
import com.tiestoettoet.create_train_parts.content.decoration.slidingHatch.SlidingHatchMovingInteraction;
import com.tiestoettoet.create_train_parts.content.decoration.slidingWindow.SlidingWindowBlock;
import com.tiestoettoet.create_train_parts.content.decoration.slidingWindow.SlidingWindowGenerator;
import com.tiestoettoet.create_train_parts.content.decoration.slidingWindow.SlidingWindowMovementBehaviour;
import com.tiestoettoet.create_train_parts.content.decoration.trainSlide.TrainSlideBlock;
import com.tiestoettoet.create_train_parts.content.decoration.trainSlide.TrainSlideGenerator;
import com.tiestoettoet.create_train_parts.content.decoration.trainSlide.TrainSlideMovementBehaviour;
import com.tiestoettoet.create_train_parts.content.decoration.trainStep.TrainStepBlock;
import com.tiestoettoet.create_train_parts.content.decoration.trainStep.TrainStepGenerator;
import com.tiestoettoet.create_train_parts.content.decoration.trainStep.TrainStepMovementBehaviour;
import com.tiestoettoet.create_train_parts.content.trains.bellow.BellowBlock;
import com.tiestoettoet.create_train_parts.content.trains.bellow.BellowGenerator;
import com.tiestoettoet.create_train_parts.content.trains.bellow.BellowMovementBehaviour;
import com.tiestoettoet.create_train_parts.foundation.collision.BellowSize;
import com.tiestoettoet.create_train_parts.content.trains.crossing.*;
import com.tiestoettoet.create_train_parts.foundation.block.connected.HorizontalCTBehaviour;
import com.tterrag.registrate.builders.BlockBuilder;
import com.tterrag.registrate.util.nullness.NonNullUnaryOperator;
import com.tterrag.registrate.util.nullness.NonNullBiConsumer;
import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateBlockstateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.block.Block;
import com.simibubi.create.content.contraptions.behaviour.DoorMovingInteraction;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlock;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorMovementBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.client.model.generators.ModelFile;

import javax.annotation.Nullable;
import java.util.function.Supplier;

import static com.simibubi.create.api.behaviour.movement.MovementBehaviour.movementBehaviour;
import static com.simibubi.create.foundation.data.CreateRegistrate.casingConnectivity;
import static com.simibubi.create.foundation.data.CreateRegistrate.connectedTextures;
import static com.simibubi.create.foundation.data.ModelGen.customItemModel;
import static com.simibubi.create.foundation.data.TagGen.axeOrPickaxe;
import static com.simibubi.create.foundation.data.TagGen.*;

public class BuilderTransformers {
    public static <B extends TrainStepBlock, P>NonNullUnaryOperator<BlockBuilder<B, P>> trainStep(String type, Supplier<CTSpriteShiftEntry> ct) {
        return trainStep(type, ct, null);
    }

    public static <B extends TrainStepBlock, P> NonNullUnaryOperator<BlockBuilder<B, P>> trainStep(String type, Supplier<CTSpriteShiftEntry> ct, @Nullable Supplier<CTSpriteShiftEntry> ct2) {
        return b -> b.initialProperties(SharedProperties::stone)
                .properties(p -> p.sound(SoundType.WOOD))
                .transform(axeOrPickaxe())
                .blockstate(new TrainStepGenerator(type)::generate)
//                .addLayer(() -> RenderType::cutoutMipped)
                .transform(axeOrPickaxe())
                .onRegister(connectedTextures(() -> ct2 != null ? new HorizontalCTBehaviour(ct.get(), ct2.get()) : new EncasedCTBehaviour(ct.get())))
                .onRegister(casingConnectivity((block, cc) -> cc.makeCasing(block, ct.get())))
                .onRegister(interactionBehaviour(new StepMovingInteraction()))
                .onRegister(movementBehaviour(new TrainStepMovementBehaviour()))
                .item()
                .tag(AllTags.AllItemTags.CONTRAPTION_CONTROLLED.tag)
//        .transform(customItemModel())
                .model((ctx, prov) ->
                        new ModelFile.UncheckedModelFile(
                                prov.modLoc("block/train_step_" + type + "/steps")
                        )
                )
                .build();
    }

    public static <B extends TrainSlideBlock, P>NonNullUnaryOperator<BlockBuilder<B, P>> trainSlide(String type, Supplier<CTSpriteShiftEntry> ct) {
        return trainSlide(type, ct, null);
    }

    public static <B extends TrainSlideBlock, P>NonNullUnaryOperator<BlockBuilder<B, P>> trainSlide(String type, Supplier<CTSpriteShiftEntry> ct, @Nullable Supplier<CTSpriteShiftEntry> ct2) {
        return b -> b.initialProperties(SharedProperties::stone)
                .properties(p -> p.sound(SoundType.WOOD))
                .transform(axeOrPickaxe())
                .blockstate(new TrainSlideGenerator(type)::generate)
//                .addLayer(() -> RenderType::cutoutMipped)
                .transform(axeOrPickaxe())
                .onRegister(connectedTextures(() -> ct2 != null ? new HorizontalCTBehaviour(ct.get(), ct2.get()) : new EncasedCTBehaviour(ct.get())))
                .onRegister(casingConnectivity((block, cc) -> cc.makeCasing(block, ct.get())))
                .onRegister(interactionBehaviour(new SlideMovingInteraction()))
                .onRegister(movementBehaviour(new TrainSlideMovementBehaviour()))
//                .loot((lr, block) -> lr.add(block, lr.createDoorTable(block)))
                .item()
                .tag(AllTags.AllItemTags.CONTRAPTION_CONTROLLED.tag)
//                .model(AssetLookup.customBlockItemModel("train_slide_" + type, "slide"))
                .model((ctx, prov) ->
                        new ModelFile.UncheckedModelFile(
                                prov.modLoc("block/train_slide_" + type + "/slide")
                        )
                )
                .build();
    }

    public static <B extends SlidingWindowBlock, P>NonNullUnaryOperator<BlockBuilder<B, P>> slidingWindow(String type, Supplier<CTSpriteShiftEntry> ct) {
        return b -> b.initialProperties(SharedProperties::stone)
                .properties(p -> p.sound(SoundType.WOOD))
                .transform(axeOrPickaxe())
                .blockstate(new SlidingWindowGenerator(type)::generate)
                .onRegister(connectedTextures(() -> new SlidingWindowCTBehaviour(ct.get())))
                .onRegister(interactionBehaviour(new WindowMovingInteraction()))
                .onRegister(movementBehaviour(new SlidingWindowMovementBehaviour()))
//                .loot((lr, block) -> lr.add(block, lr.createDoorTable(block)))
//                .addLayer(() -> RenderType::cutoutMipped)
                .item()
                .tag(AllTags.AllItemTags.CONTRAPTION_CONTROLLED.tag)
                .model((ctx, prov) ->
                        new ModelFile.UncheckedModelFile(
                                prov.modLoc("block/sliding_windows/" + type)
                        )
                )
                .build();
    }

    public static <B extends SlidingHatchBlock, P> NonNullUnaryOperator<BlockBuilder<B, P>> slidingHatch(String type,
            Supplier<CTSpriteShiftEntry> ct) {
        return b -> b.initialProperties(SharedProperties::stone)
                .properties(p -> p.noOcclusion())
                .transform(axeOrPickaxe())
                .blockstate(slidingHatchBlockstate(type))
                .onRegister(connectedTextures(() -> new SlidingHatchCTBehaviour(ct.get())))
                .onRegister(interactionBehaviour(new SlidingHatchMovingInteraction()))
                .onRegister(movementBehaviour(new SlidingHatchMovementBehaviour()))
                .item()
                .tag(AllTags.AllItemTags.CONTRAPTION_CONTROLLED.tag)
                .model((ctx, prov) -> prov.withExistingParent(ctx.getName(),
                        prov.modLoc("block/sliding_hatches/" + type + "_bottom")))
                .build();
    }

    public static <B extends SlidingHatchBlock, P> NonNullUnaryOperator<BlockBuilder<B, P>> copycatSlidingHatch() {
        return b -> b.transform(copycat())
                .blockstate(slidingHatchBlockstate("copycat"))
                .onRegister(interactionBehaviour(new SlidingHatchMovingInteraction()))
                .onRegister(movementBehaviour(new SlidingHatchMovementBehaviour()))
                .item()
                .tag(AllTags.AllItemTags.CONTRAPTION_CONTROLLED.tag)
                .model((ctx, prov) -> prov.withExistingParent(ctx.getName(),
                        prov.modLoc("block/sliding_hatches/copycat_bottom")))
                .build();
    }

    /**
     * Hatches never turn with the way they slide, so only the half picks the model.
     */
    private static <B extends SlidingHatchBlock> NonNullBiConsumer<DataGenContext<Block, B>, RegistrateBlockstateProvider>
            slidingHatchBlockstate(String type) {
        return (ctx, prov) -> prov.getVariantBuilder(ctx.get())
                .forAllStatesExcept(state -> ConfiguredModel.builder()
                        .modelFile(prov.models().getExistingFile(prov.modLoc("block/sliding_hatches/" + type + "_"
                                + state.getValue(SlidingHatchBlock.HALF).getSerializedName())))
                        .build(),
                        SlidingHatchBlock.SLIDE, SlidingHatchBlock.OPEN, SlidingHatchBlock.POWERED,
                        SlidingHatchBlock.VISIBLE);
    }

    /**
     * Shared by the copycat train parts. Like Create's copycats they draw in
     * whichever layer the copied block needs and tint like it.
     */
    private static <B extends Block, P> NonNullUnaryOperator<BlockBuilder<B, P>> copycat() {
        return b -> b.initialProperties(SharedProperties::softMetal)
                .properties(p -> p.noOcclusion()
                        .mapColor(MapColor.NONE))
                .transform(axeOrPickaxe())
                .onRegister(CreateRegistrate.blockModel(() -> CopycatTrainPartModel::new))
                .color(() -> CopycatTrainPartColor::new)
                .recipe((c, p) -> p.stonecutting(DataIngredient.tag(CommonMetal.ZINC.ingots),
                        RecipeCategory.BUILDING_BLOCKS, c::get, 1));
    }

    public static <B extends TrainStepBlock, P> NonNullUnaryOperator<BlockBuilder<B, P>> copycatTrainStep() {
        return b -> b.transform(copycat())
                .blockstate(new TrainStepGenerator("copycat")::generate)
                .onRegister(interactionBehaviour(new StepMovingInteraction()))
                .onRegister(movementBehaviour(new TrainStepMovementBehaviour()))
                .item()
                .tag(AllTags.AllItemTags.CONTRAPTION_CONTROLLED.tag)
                .model((ctx, prov) -> new ModelFile.UncheckedModelFile(prov.modLoc("block/train_step_copycat/steps")))
                .build();
    }

    public static <B extends TrainSlideBlock, P> NonNullUnaryOperator<BlockBuilder<B, P>> copycatTrainSlide() {
        return b -> b.transform(copycat())
                .blockstate(new TrainSlideGenerator("copycat")::generate)
                .onRegister(interactionBehaviour(new SlideMovingInteraction()))
                .onRegister(movementBehaviour(new TrainSlideMovementBehaviour()))
                .item()
                .tag(AllTags.AllItemTags.CONTRAPTION_CONTROLLED.tag)
                .model((ctx, prov) -> new ModelFile.UncheckedModelFile(prov.modLoc("block/train_slide_copycat/slide")))
                .build();
    }

    public static <B extends SlidingWindowBlock, P> NonNullUnaryOperator<BlockBuilder<B, P>> copycatSlidingWindow() {
        return b -> b.transform(copycat())
                .blockstate(new SlidingWindowGenerator("copycat")::generate)
                .onRegister(interactionBehaviour(new WindowMovingInteraction()))
                .onRegister(movementBehaviour(new SlidingWindowMovementBehaviour()))
                .item()
                .tag(AllTags.AllItemTags.CONTRAPTION_CONTROLLED.tag)
                .model((ctx, prov) -> new ModelFile.UncheckedModelFile(prov.modLoc("block/sliding_windows/copycat")))
                .build();
    }

    /**
     * Create's sliding and folding doors with a copycat frame. Their models are
     * made by build_door_models.py from the windows of Create's doors.
     */
    public static <B extends SlidingDoorBlock, P> NonNullUnaryOperator<BlockBuilder<B, P>> copycatSlidingDoor() {
        return b -> b.transform(copycat())
                .properties(p -> p.strength(3.0F, 6.0F))
                .blockstate((c, p) -> {
                    ModelFile bottom = p.models().getExistingFile(p.modLoc("block/" + c.getName() + "/block_bottom"));
                    ModelFile top = p.models().getExistingFile(p.modLoc("block/" + c.getName() + "/block_top"));
                    p.doorBlock(c.get(), bottom, bottom, bottom, bottom, top, top, top, top);
                })
                .onRegister(interactionBehaviour(new DoorMovingInteraction()))
                .onRegister(movementBehaviour(new SlidingDoorMovementBehaviour()))
                .tag(BlockTags.DOORS)
                .tag(BlockTags.WOODEN_DOORS) // for villager AI, as Create's
                .tag(AllTags.AllBlockTags.NON_DOUBLE_DOOR.tag)
                .loot((lr, block) -> lr.add(block, lr.createDoorTable(block)))
                .item()
                .tag(ItemTags.DOORS)
                .tag(AllTags.AllItemTags.CONTRAPTION_CONTROLLED.tag)
                .model((c, p) -> p.generated(c, p.modLoc("item/" + c.getName())))
                .build();
    }

    /**
     * Same as Create's bogeys, with a top plate of its own to swap the model of.
     */
    public static <B extends StandardBogeyBlock, P> NonNullUnaryOperator<BlockBuilder<B, P>> jacobsBogey() {
        return b -> b.initialProperties(SharedProperties::softMetal)
                .properties(p -> p.sound(SoundType.NETHERITE_BLOCK))
                .properties(p -> p.noOcclusion())
                .transform(pickaxeOnly())
                .blockstate((c, p) -> BlockStateGen.horizontalAxisBlock(c, p, s -> p.models()
                        .getExistingFile(p.modLoc("block/jacobs_bogey/top"))))
                .loot((p, l) -> p.dropOther(l, com.simibubi.create.AllBlocks.RAILWAY_CASING.get()));
    }

    public static <B extends CrossingBlock, P>NonNullUnaryOperator<BlockBuilder<B, P>> crossing() {
        return b -> b.initialProperties(SharedProperties::softMetal)
                .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
                .properties(p -> p.sound(SoundType.NETHERITE_BLOCK))
                .loot((lt, block) -> lt.add(block, CrossingBlock.buildLootTable()))
                .blockstate(new CrossingGenerator()::generate)
                .transform(axeOnly())

//                .loot((lr, block) -> lr.add(block, lr.createDoorTable(block)))
//                .addLayer(() -> RenderType::cutoutMipped)
//                .addLayer(() -> RenderType::translucent)
                .item()
                .model(AssetLookup.customBlockItemModel("crossing", "item"))
                .build();
    }

    public static <B extends ArmExtenderBlock, P>NonNullUnaryOperator<BlockBuilder<B, P>> armExtender() {
        return b -> b.initialProperties(SharedProperties::softMetal)
                .properties(p -> p.mapColor(MapColor.COLOR_GRAY))
                .properties(p -> p.sound(SoundType.NETHERITE_BLOCK))
                .blockstate(new ArmExtenderGenerator()::generate)
                .transform(axeOnly())
//                .addLayer(() -> RenderType::cutoutMipped)
//                .blockstate((ctx, prov) -> {})
                .item()
                .model(AssetLookup.customBlockItemModel("crossing", "arm_item"))
                .build();
    }
	public static <B extends PoleBlock, P>NonNullUnaryOperator<BlockBuilder<B, P>> pole() {
		return b -> b.initialProperties(SharedProperties::softMetal)
			.properties(p -> p.mapColor(MapColor.COLOR_GRAY))
			.properties(p -> p.sound(SoundType.NETHERITE_BLOCK))
			.blockstate(new PoleGenerator()::generate)
			.transform(axeOnly())
			.item()
			.model(AssetLookup.customBlockItemModel("crossing", "pole_item"))
			.build();
	}

    public static <B extends BellowBlock, P>NonNullUnaryOperator<BlockBuilder<B, P>> bellow(BellowSize size) {
		return b -> b.initialProperties(SharedProperties::softMetal)
			.properties(p -> p.mapColor(MapColor.COLOR_GRAY))
			.properties(p -> p.sound(SoundType.NETHERITE_BLOCK))
			// The collision shape grows a passage on Sable sub-levels, and
			// Minecraft only asks the block again for shapes that may change
			.properties(p -> p.dynamicShape())
			.blockstate(new BellowGenerator()::generate)
			.transform(pickaxeOnly())
			.onRegister(movementBehaviour(new BellowMovementBehaviour()))
			.item()
//			.model(AssetLookup.customBlockItemModel("bellow", "item_" + size.format()))
			.model((c, p) -> p.blockSprite(c, p.modLoc("item/bellow/" + size.width() + "x" + size.height())))
			.build();
	}

}
