package com.tiestoettoet.create_train_parts.foundation.data.recipe;

import com.google.common.base.Supplier;
import com.google.common.collect.ImmutableList;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.AllItems;
import com.simibubi.create.AllTags.AllItemTags;
import com.simibubi.create.api.data.recipe.BaseRecipeProvider;
import com.simibubi.create.content.decoration.palettes.AllPaletteBlocks;
import com.simibubi.create.content.decoration.palettes.AllPaletteStoneTypes;
import com.simibubi.create.content.equipment.toolbox.ToolboxDyeingRecipe;
import com.simibubi.create.foundation.data.recipe.CommonMetal;
import com.simibubi.create.foundation.data.recipe.CreateStandardRecipeGen;
import com.simibubi.create.foundation.data.recipe.Mods;
import com.simibubi.create.foundation.mixin.accessor.MappedRegistryAccessor;
import com.simibubi.create.foundation.recipe.ItemCopyingRecipe;
import com.tiestoettoet.create_train_parts.AllBlocks;
import com.tiestoettoet.create_train_parts.CreateTrainParts;
import com.tiestoettoet.create_train_parts.content.trains.accumulator.AccumulatorFeature;
import com.tiestoettoet.create_train_parts.content.trains.catenary.CatenaryFeature;
import com.tiestoettoet.create_train_parts.content.trains.turntable.TrackTurntableFeature;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.entry.ItemProviderEntry;
import net.createmod.catnip.registry.RegisteredObjectsHelper;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;
import org.jetbrains.annotations.Nullable;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import static com.simibubi.create.foundation.data.recipe.CommonMetal.*;

/**
 * Create's own Data Generation for all vanilla recipe types.
 *
 * @see ShapedRecipeBuilder
 * @see ShapelessRecipeBuilder
 * @see SimpleCookingRecipeBuilder
 * @see SmithingTransformRecipeBuilder
 * @see SpecialRecipeBuilder
 */
@SuppressWarnings("unused")
public final class CreateTrainPartsStandardRecipeGen extends BaseRecipeProvider {
	final List<GeneratedRecipe> all = new ArrayList<>();

	/*
	 * Recipes are added through fields, so one can navigate to the right one easily
	 *
	 * (Ctrl-o) in Eclipse
	 */

	private Marker MATERIALS = enterFolder("materials");

	GeneratedRecipe
		ANDESITE_SLIDING_WINDOW = create(AllBlocks.ANDESITE_SLIDING_WINDOW).returns(1)
				.unlockedBy(com.simibubi.create.AllBlocks.FRAMED_GLASS_TRAPDOOR::get)
				.viaShapeless(b -> b.requires(com.simibubi.create.AllBlocks.FRAMED_GLASS_TRAPDOOR.get())
					.requires(com.simibubi.create.AllBlocks.ANDESITE_CASING.get())),
	BRASS_SLIDING_WINDOW = create(AllBlocks.BRASS_SLIDING_WINDOW).returns(1)
			.unlockedBy(com.simibubi.create.AllBlocks.FRAMED_GLASS_TRAPDOOR::get)
			.viaShapeless(b -> b.requires(com.simibubi.create.AllBlocks.FRAMED_GLASS_TRAPDOOR.get())
					.requires(com.simibubi.create.AllBlocks.BRASS_CASING.get())),
	COPPER_SLIDING_WINDOW = create(AllBlocks.COPPER_SLIDING_WINDOW).returns(1)
			.unlockedBy(com.simibubi.create.AllBlocks.FRAMED_GLASS_TRAPDOOR::get)
			.viaShapeless(b -> b.requires(com.simibubi.create.AllBlocks.FRAMED_GLASS_TRAPDOOR.get())
					.requires(com.simibubi.create.AllBlocks.COPPER_CASING.get())),
	GLASS_SLIDING_WINDOW = create(AllBlocks.GLASS_SLIDING_WINDOW).returns(1)
			.unlockedBy(com.simibubi.create.AllBlocks.FRAMED_GLASS_TRAPDOOR::get)
			.viaShapeless(b -> b.requires(com.simibubi.create.AllBlocks.FRAMED_GLASS_TRAPDOOR.get())
					.requires(AllPaletteBlocks.FRAMED_GLASS.get())),
	TRAIN_SLIDING_WINDOW = create(AllBlocks.TRAIN_SLIDING_WINDOW).returns(1)
			.unlockedBy(com.simibubi.create.AllBlocks.FRAMED_GLASS_TRAPDOOR::get)
			.viaShapeless(b -> b.requires(com.simibubi.create.AllBlocks.FRAMED_GLASS_TRAPDOOR.get())
					.requires(com.simibubi.create.AllBlocks.RAILWAY_CASING.get())),

	// A hatch is a window laid flat, so each turns into the other
	GLASS_SLIDING_HATCH = create(AllBlocks.GLASS_SLIDING_HATCH).withSuffix("_from_window").returns(1)
			.unlockedBy(AllBlocks.GLASS_SLIDING_WINDOW::get)
			.viaShapeless(b -> b.requires(AllBlocks.GLASS_SLIDING_WINDOW.get())),
	GLASS_SLIDING_WINDOW_FROM_HATCH = create(AllBlocks.GLASS_SLIDING_WINDOW).withSuffix("_from_hatch").returns(1)
			.unlockedBy(AllBlocks.GLASS_SLIDING_HATCH::get)
			.viaShapeless(b -> b.requires(AllBlocks.GLASS_SLIDING_HATCH.get())),

	ANDESITE_SLIDING_HATCH = create(AllBlocks.ANDESITE_SLIDING_HATCH).withSuffix("_from_window").returns(1)
			.unlockedBy(AllBlocks.ANDESITE_SLIDING_WINDOW::get)
			.viaShapeless(b -> b.requires(AllBlocks.ANDESITE_SLIDING_WINDOW.get())),
	ANDESITE_SLIDING_WINDOW_FROM_HATCH = create(AllBlocks.ANDESITE_SLIDING_WINDOW).withSuffix("_from_hatch").returns(1)
			.unlockedBy(AllBlocks.ANDESITE_SLIDING_HATCH::get)
			.viaShapeless(b -> b.requires(AllBlocks.ANDESITE_SLIDING_HATCH.get())),

	BRASS_SLIDING_HATCH = create(AllBlocks.BRASS_SLIDING_HATCH).withSuffix("_from_window").returns(1)
			.unlockedBy(AllBlocks.BRASS_SLIDING_WINDOW::get)
			.viaShapeless(b -> b.requires(AllBlocks.BRASS_SLIDING_WINDOW.get())),
	BRASS_SLIDING_WINDOW_FROM_HATCH = create(AllBlocks.BRASS_SLIDING_WINDOW).withSuffix("_from_hatch").returns(1)
			.unlockedBy(AllBlocks.BRASS_SLIDING_HATCH::get)
			.viaShapeless(b -> b.requires(AllBlocks.BRASS_SLIDING_HATCH.get())),

	COPPER_SLIDING_HATCH = create(AllBlocks.COPPER_SLIDING_HATCH).withSuffix("_from_window").returns(1)
			.unlockedBy(AllBlocks.COPPER_SLIDING_WINDOW::get)
			.viaShapeless(b -> b.requires(AllBlocks.COPPER_SLIDING_WINDOW.get())),
	COPPER_SLIDING_WINDOW_FROM_HATCH = create(AllBlocks.COPPER_SLIDING_WINDOW).withSuffix("_from_hatch").returns(1)
			.unlockedBy(AllBlocks.COPPER_SLIDING_HATCH::get)
			.viaShapeless(b -> b.requires(AllBlocks.COPPER_SLIDING_HATCH.get())),

	TRAIN_SLIDING_HATCH = create(AllBlocks.TRAIN_SLIDING_HATCH).withSuffix("_from_window").returns(1)
			.unlockedBy(AllBlocks.TRAIN_SLIDING_WINDOW::get)
			.viaShapeless(b -> b.requires(AllBlocks.TRAIN_SLIDING_WINDOW.get())),
	TRAIN_SLIDING_WINDOW_FROM_HATCH = create(AllBlocks.TRAIN_SLIDING_WINDOW).withSuffix("_from_hatch").returns(1)
			.unlockedBy(AllBlocks.TRAIN_SLIDING_HATCH::get)
			.viaShapeless(b -> b.requires(AllBlocks.TRAIN_SLIDING_HATCH.get())),

	COPYCAT_SLIDING_HATCH = create(AllBlocks.COPYCAT_SLIDING_HATCH).withSuffix("_from_window").returns(1)
			.unlockedBy(AllBlocks.COPYCAT_SLIDING_WINDOW::get)
			.viaShapeless(b -> b.requires(AllBlocks.COPYCAT_SLIDING_WINDOW.get())),
	COPYCAT_SLIDING_WINDOW_FROM_HATCH = create(AllBlocks.COPYCAT_SLIDING_WINDOW).withSuffix("_from_hatch").returns(1)
			.unlockedBy(AllBlocks.COPYCAT_SLIDING_HATCH::get)
			.viaShapeless(b -> b.requires(AllBlocks.COPYCAT_SLIDING_HATCH.get())),

	TRAIN_STEP_ANDESITE = create(AllBlocks.TRAIN_STEP_ANDESITE).returns(1)
			.unlockedBy(com.simibubi.create.AllBlocks.ANDESITE_CASING::get)
			.viaShaped(b -> b.define('X', anyStairs())
					.define('#', com.simibubi.create.AllBlocks.ANDESITE_CASING.get())
					.pattern("X#")),
	TRAIN_STEP_BRASS = create(AllBlocks.TRAIN_STEP_BRASS).returns(1)
			.unlockedBy(com.simibubi.create.AllBlocks.BRASS_CASING::get)
			.viaShaped(b -> b.define('X', anyStairs())
					.define('#', com.simibubi.create.AllBlocks.BRASS_CASING.get())
					.pattern("X#")),
	TRAIN_STEP_COPPER = create(AllBlocks.TRAIN_STEP_COPPER).returns(1)
			.unlockedBy(com.simibubi.create.AllBlocks.COPPER_CASING::get)
			.viaShaped(b -> b.define('X', anyStairs())
					.define('#', com.simibubi.create.AllBlocks.COPPER_CASING.get())
					.pattern("X#")),
	TRAIN_STEP_TRAIN = create(AllBlocks.TRAIN_STEP_TRAIN).returns(1)
			.unlockedBy(com.simibubi.create.AllBlocks.RAILWAY_CASING::get)
			.viaShaped(b -> b.define('X', anyStairs())
					.define('#', com.simibubi.create.AllBlocks.RAILWAY_CASING.get())
					.pattern("X#")),

	TRAIN_SLIDE_ANDESITE = create(AllBlocks.TRAIN_SLIDE_ANDESITE).returns(1)
			.unlockedBy(com.simibubi.create.AllBlocks.ANDESITE_CASING::get)
			.viaShaped(b -> b.define('X', AllBlocks.TRAIN_STEP_ANDESITE.get())
					.define('#', com.simibubi.create.AllBlocks.ANDESITE_CASING.get())
					.pattern("X#")),
	TRAIN_SLIDE_BRASS = create(AllBlocks.TRAIN_SLIDE_BRASS).returns(1)
			.unlockedBy(com.simibubi.create.AllBlocks.BRASS_CASING::get)
			.viaShaped(b -> b.define('X', AllBlocks.TRAIN_STEP_BRASS.get())
					.define('#', com.simibubi.create.AllBlocks.BRASS_CASING.get())
					.pattern("X#")),
	TRAIN_SLIDE_COPPER = create(AllBlocks.TRAIN_SLIDE_COPPER).returns(1)
			.unlockedBy(com.simibubi.create.AllBlocks.COPPER_CASING::get)
			.viaShaped(b -> b.define('X', AllBlocks.TRAIN_STEP_COPPER.get())
					.define('#', com.simibubi.create.AllBlocks.COPPER_CASING.get())
					.pattern("X#")),
	TRAIN_SLIDE_TRAIN = create(AllBlocks.TRAIN_SLIDE_TRAIN).returns(1)
			.unlockedBy(com.simibubi.create.AllBlocks.RAILWAY_CASING::get)
			.viaShaped(b -> b.define('X', AllBlocks.TRAIN_STEP_TRAIN.get())
					.define('#', com.simibubi.create.AllBlocks.RAILWAY_CASING.get())
					.pattern("X#")),

    CROSSING = create(AllBlocks.CROSSING).returns(1)
			.unlockedBy(com.simibubi.create.AllBlocks.ANDESITE_CASING::get)
            .viaShaped(b -> b.define('C', com.simibubi.create.AllBlocks.ANDESITE_CASING.get())
                    .define('T', AllItems.ELECTRON_TUBE)
                    .define('F', ItemTags.FENCES)
                    .define('S', AllItems.IRON_SHEET)
                    .pattern("TC ")
                    .pattern("TCF")
                    .pattern(" S ")),

    ARM_EXTENDER = create(AllBlocks.ARM_EXTENDER).returns(4)
			.unlockedBy(com.simibubi.create.AllBlocks.ANDESITE_CASING::get)
            .viaShaped(b -> b.define('F', ItemTags.FENCES)
					.pattern("FF")),

	POLE = create(AllBlocks.POLE).returns(4)
		.unlockedBy(com.simibubi.create.AllBlocks.ANDESITE_CASING::get)
		.viaShapeless(b -> b.requires(com.simibubi.create.AllBlocks.ANDESITE_CASING.get())
			.requires(com.simibubi.create.AllBlocks.SHAFT)),

	BELLOW_1X2 = create(AllBlocks.BELLOW_1X2).returns(1)
		.unlockedBy(AllItems.BELT_CONNECTOR::get)
		.viaShaped(b -> b.define('B', AllItems.BELT_CONNECTOR)
			.pattern("B")
			.pattern("B")),

	BELLOW_2X2 = create(AllBlocks.BELLOW_2X2).returns(1)
		.unlockedBy(AllItems.BELT_CONNECTOR::get)
		.viaShaped(b -> b.define('B', AllItems.BELT_CONNECTOR)
			.pattern("BB")
			.pattern("BB")),

	BELLOW_2X3 = create(AllBlocks.BELLOW_2X3).returns(1)
		.unlockedBy(AllItems.BELT_CONNECTOR::get)
		.viaShaped(b -> b.define('B', AllItems.BELT_CONNECTOR)
			.pattern("BB")
			.pattern("BB")
			.pattern("BB")),

	BELLOW_3X2 = create(AllBlocks.BELLOW_3X2).returns(1)
		.unlockedBy(AllItems.BELT_CONNECTOR::get)
		.viaShaped(b -> b.define('B', AllItems.BELT_CONNECTOR)
			.pattern("BBB")
			.pattern("BBB")),

	BELLOW_3X3 = create(AllBlocks.BELLOW_3X3).returns(1)
		.unlockedBy(AllItems.BELT_CONNECTOR::get)
		.viaShaped(b -> b.define('B', AllItems.BELT_CONNECTOR)
			.pattern("BBB")
			.pattern("BBB")
			.pattern("BBB")),

	WOODEN_GIRDER = create(CatenaryFeature.WOODEN_GIRDER).returns(8)
		.unlockedBy(AllItems.ANDESITE_ALLOY::get)
		.viaShaped(b -> b.define('P', ItemTags.PLANKS)
			.define('A', AllItems.ANDESITE_ALLOY)
			.pattern("PPP")
			.pattern("AAA")),

	MODERN_CATENARY_CONNECTOR = create(CatenaryFeature.CATENARY_CONNECTOR).returns(2)
		.unlockedBy(AllItems.ANDESITE_ALLOY::get)
		.viaShaped(b -> b.define('S', AllItems.IRON_SHEET)
			.define('A', AllItems.ANDESITE_ALLOY)
			.pattern("S")
			.pattern("A")),

	WOODEN_CATENARY_CONNECTOR = create(CatenaryFeature.WOODEN_CATENARY_CONNECTOR).returns(2)
		.unlockedBy(AllItems.ANDESITE_ALLOY::get)
		.viaShaped(b -> b.define('P', ItemTags.PLANKS)
			.define('A', AllItems.ANDESITE_ALLOY)
			.pattern("P")
			.pattern("A")),

	CATENARY_GENERATOR = create(CatenaryFeature.CATENARY_GENERATOR).returns(1)
		.unlockedBy(com.simibubi.create.AllBlocks.COPPER_CASING::get)
		.viaShaped(b -> b.define('T', AllItems.ELECTRON_TUBE)
			.define('S', com.simibubi.create.AllBlocks.SHAFT.get())
			.define('C', com.simibubi.create.AllBlocks.COPPER_CASING.get())
			.define('P', AllItems.COPPER_SHEET)
			.pattern(" T ")
			.pattern("SCS")
			.pattern(" P ")),

	CATENARY_WIRE = create(CatenaryFeature.CATENARY_WIRE).returns(4)
		.unlockedBy(AllItems.COPPER_SHEET::get)
		.viaShapeless(b -> b.requires(AllItems.COPPER_SHEET)
			.requires(AllItems.COPPER_SHEET)
			.requires(AllItems.IRON_SHEET)),

	POWER_CABLE = create(CatenaryFeature.POWER_CABLE).returns(4)
		.unlockedBy(AllItems.COPPER_SHEET::get)
		.viaShapeless(b -> b.requires(AllItems.COPPER_SHEET)
			.requires(Items.DRIED_KELP)
			.requires(Items.DRIED_KELP)),

	MODERN_PANTOGRAPH = create(CatenaryFeature.PANTOGRAPH).returns(1)
		.unlockedBy(AllItems.ELECTRON_TUBE::get)
		.viaShaped(b -> b.define('C', AllItems.COPPER_SHEET)
			.define('B', Items.IRON_BARS)
			.define('A', AllItems.ANDESITE_ALLOY)
			.define('T', AllItems.ELECTRON_TUBE)
			.pattern("CCC")
			.pattern(" B ")
			.pattern("ATA")),

	WOODEN_PANTOGRAPH = create(CatenaryFeature.WOODEN_PANTOGRAPH).returns(1)
		.unlockedBy(AllItems.ELECTRON_TUBE::get)
		.viaShaped(b -> b.define('C', AllItems.COPPER_SHEET)
			.define('S', Items.STICK)
			.define('P', ItemTags.PLANKS)
			.define('T', AllItems.ELECTRON_TUBE)
			.pattern("CCC")
			.pattern(" S ")
			.pattern("PTP")),

	TRAIN_ACCUMULATOR = create(AccumulatorFeature.TRAIN_ACCUMULATOR).returns(1)
		.unlockedBy(com.simibubi.create.AllBlocks.COPPER_CASING::get)
		.viaShaped(b -> b.define('P', AllItems.COPPER_SHEET)
			.define('R', Items.REDSTONE)
			.define('C', com.simibubi.create.AllBlocks.COPPER_CASING.get())
			.pattern(" P ")
			.pattern("RCR")
			.pattern(" P ")),

	TRACK_TURNTABLE = create(TrackTurntableFeature.TRACK_TURNTABLE).returns(1)
		.unlockedBy(com.simibubi.create.AllBlocks.RAILWAY_CASING::get)
		.viaShaped(b -> b.define('T', com.simibubi.create.AllBlocks.TRACK.get())
			.define('C', com.simibubi.create.AllBlocks.RAILWAY_CASING.get())
			.define('S', com.simibubi.create.AllBlocks.SHAFT.get())
			.pattern("T")
			.pattern("C")
			.pattern("S"));


	/*
	 * End of recipe list
	 */

	static class Marker {
	}

	String currentFolder = "";

	Marker enterFolder(String folder) {
		currentFolder = folder;
		return new Marker();
	}

	/**
	 * Any stairs, also listing the wooden stairs tag on its own. Some mods ship
	 * a broken minecraft:stairs tag that fails to load and ends up empty, and
	 * the train steps would otherwise become uncraftable alongside them.
	 */
	private static Ingredient anyStairs() {
		return Ingredient.fromValues(Stream.of(
			new Ingredient.TagValue(ItemTags.STAIRS),
			new Ingredient.TagValue(ItemTags.WOODEN_STAIRS)));
	}

	GeneratedRecipeBuilder create(Supplier<ItemLike> result) {
		return new GeneratedRecipeBuilder(currentFolder, result);
	}

	GeneratedRecipeBuilder create(ResourceLocation result) {
		return new GeneratedRecipeBuilder(currentFolder, result);
	}

	GeneratedRecipeBuilder create(ItemProviderEntry<? extends ItemLike, ? extends ItemLike> result) {
		return create(result::get);
	}

	GeneratedRecipe createSpecial(Function<CraftingBookCategory, Recipe<?>> builder, String recipeType,
								  String path) {
		ResourceLocation location = CreateTrainParts.asResource(recipeType + "/" + currentFolder + "/" + path);
		return register(consumer -> {
			SpecialRecipeBuilder b = SpecialRecipeBuilder.special(builder);
			b.save(consumer, location.toString());
		});
	}

	GeneratedRecipe blastCrushedMetal(Supplier<? extends ItemLike> result, Supplier<? extends ItemLike> ingredient) {
		return create(result::get).withSuffix("_from_crushed")
			.viaCooking(ingredient)
			.rewardXP(.1f)
			.inBlastFurnace();
	}

	GeneratedRecipe blastModdedCrushedMetal(ItemEntry<? extends Item> ingredient, CommonMetal metal) {
		for (Mods mod : metal.mods) {
			String metalName = metal.getName(mod);
			ResourceLocation ingot = mod.ingotOf(metalName);
			String modId = mod.getId();
			create(ingot).withSuffix("_compat_" + modId)
				.whenModLoaded(modId)
				.viaCooking(ingredient::get)
				.rewardXP(.1f)
				.inBlastFurnace();
		}
		return null;
	}

	GeneratedRecipe recycleGlass(BlockEntry<? extends Block> ingredient) {
		return create(() -> Blocks.GLASS).withSuffix("_from_" + ingredient.getId()
				.getPath())
			.viaCooking(ingredient::get)
			.forDuration(50)
			.inFurnace();
	}

	GeneratedRecipe recycleGlassPane(BlockEntry<? extends Block> ingredient) {
		return create(() -> Blocks.GLASS_PANE).withSuffix("_from_" + ingredient.getId()
				.getPath())
			.viaCooking(ingredient::get)
			.forDuration(50)
			.inFurnace();
	}

	GeneratedRecipe metalCompacting(List<ItemProviderEntry<? extends ItemLike, ? extends ItemLike>> variants,
									List<Supplier<TagKey<Item>>> ingredients) {
		GeneratedRecipe result = null;
		for (int i = 0; i + 1 < variants.size(); i++) {
			ItemProviderEntry<? extends ItemLike, ? extends ItemLike> currentEntry = variants.get(i);
			ItemProviderEntry<? extends ItemLike, ? extends ItemLike> nextEntry = variants.get(i + 1);
			Supplier<TagKey<Item>> currentIngredient = ingredients.get(i);
			Supplier<TagKey<Item>> nextIngredient = ingredients.get(i + 1);

			result = create(nextEntry).withSuffix("_from_compacting")
				.unlockedBy(currentEntry::get)
				.viaShaped(b -> b.pattern("###")
					.pattern("###")
					.pattern("###")
					.define('#', currentIngredient.get()));

			result = create(currentEntry).returns(9)
				.withSuffix("_from_decompacting")
				.unlockedBy(nextEntry::get)
				.viaShapeless(b -> b.requires(nextIngredient.get()));
		}
		return result;
	}

	GeneratedRecipe conversionCycle(List<ItemProviderEntry<? extends ItemLike, ? extends ItemLike>> cycle) {
		GeneratedRecipe result = null;
		for (int i = 0; i < cycle.size(); i++) {
			ItemProviderEntry<? extends ItemLike, ? extends ItemLike> currentEntry = cycle.get(i);
			ItemProviderEntry<? extends ItemLike, ? extends ItemLike> nextEntry = cycle.get((i + 1) % cycle.size());
			result = create(nextEntry).withSuffix("_from_conversion")
				.unlockedBy(currentEntry::get)
				.viaShapeless(b -> b.requires(currentEntry.get()));
		}
		return result;
	}

	GeneratedRecipe clearData(ItemProviderEntry<? extends ItemLike, ? extends ItemLike> item) {
		return create(item).withSuffix("_clear")
			.unlockedBy(item::get)
			.viaShapeless(b -> b.requires(item.get()));
	}

	@Override
	public void buildRecipes(RecipeOutput output) {
		all.forEach(c -> c.register(output));
		CreateTrainParts.LOGGER.info("{} registered {} recipe{}", getName(), all.size(), all.size() == 1 ? "" : "s");
	}

	protected GeneratedRecipe register(GeneratedRecipe recipe) {
		all.add(recipe);
		return recipe;
	}

	class GeneratedRecipeBuilder {

		private String path;
		private String suffix;
		private Supplier<? extends ItemLike> result;
		private ResourceLocation compatDatagenOutput;
		List<ICondition> recipeConditions;

		private Supplier<ItemPredicate> unlockedBy;
		private int amount;

		private GeneratedRecipeBuilder(String path) {
			this.path = path;
			this.recipeConditions = new ArrayList<>();
			this.suffix = "";
			this.amount = 1;
		}

		public GeneratedRecipeBuilder(String path, Supplier<? extends ItemLike> result) {
			this(path);
			this.result = result;
		}

		public GeneratedRecipeBuilder(String path, ResourceLocation result) {
			this(path);
			this.compatDatagenOutput = result;
		}

		GeneratedRecipeBuilder returns(int amount) {
			this.amount = amount;
			return this;
		}

		GeneratedRecipeBuilder unlockedBy(Supplier<? extends ItemLike> item) {
			this.unlockedBy = () -> ItemPredicate.Builder.item()
				.of(item.get())
				.build();
			return this;
		}

		GeneratedRecipeBuilder unlockedByTag(Supplier<TagKey<Item>> tag) {
			this.unlockedBy = () -> ItemPredicate.Builder.item()
				.of(tag.get())
				.build();
			return this;
		}

		GeneratedRecipeBuilder whenModLoaded(String modid) {
			return withCondition(new ModLoadedCondition(modid));
		}

		GeneratedRecipeBuilder whenModMissing(String modid) {
			return withCondition(new NotCondition(new ModLoadedCondition(modid)));
		}

		GeneratedRecipeBuilder withCondition(ICondition condition) {
			recipeConditions.add(condition);
			return this;
		}

		GeneratedRecipeBuilder withSuffix(String suffix) {
			this.suffix = suffix;
			return this;
		}

		// FIXME 5.1 refactor - recipe categories as markers instead of sections?
		GeneratedRecipe viaShaped(UnaryOperator<ShapedRecipeBuilder> builder) {
			return register(consumer -> {
				ShapedRecipeBuilder b =
					builder.apply(ShapedRecipeBuilder.shaped(RecipeCategory.MISC, result.get(), amount));
				if (unlockedBy != null)
					b.unlockedBy("has_item", inventoryTrigger(unlockedBy.get()));
				b.save(consumer, createLocation("crafting"));
			});
		}

		GeneratedRecipe viaShapeless(UnaryOperator<ShapelessRecipeBuilder> builder) {
			return register(recipeOutput -> {
				ShapelessRecipeBuilder b =
					builder.apply(ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, result.get(), amount));
				if (unlockedBy != null)
					b.unlockedBy("has_item", inventoryTrigger(unlockedBy.get()));

				RecipeOutput conditionalOutput = recipeOutput.withConditions(recipeConditions.toArray(new ICondition[0]));

				b.save(conditionalOutput, createLocation("crafting"));
			});
		}

		GeneratedRecipe viaNetheriteSmithing(Supplier<? extends Item> base, Supplier<Ingredient> upgradeMaterial) {
			return register(consumer -> {
				SmithingTransformRecipeBuilder b =
					SmithingTransformRecipeBuilder.smithing(Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),
						Ingredient.of(base.get()), upgradeMaterial.get(), RecipeCategory.COMBAT, result.get()
							.asItem());
				b.unlocks("has_item", inventoryTrigger(ItemPredicate.Builder.item()
					.of(base.get())
					.build()));
				b.save(consumer, createLocation("crafting"));
			});
		}

		private ResourceLocation createSimpleLocation(String recipeType) {
			return CreateTrainParts.asResource(recipeType + "/" + getRegistryName().getPath() + suffix);
		}

		private ResourceLocation createLocation(String recipeType) {
			return CreateTrainParts.asResource(recipeType + "/" + path + "/" + getRegistryName().getPath() + suffix);
		}

		private ResourceLocation getRegistryName() {
			return compatDatagenOutput == null ? RegisteredObjectsHelper.getKeyOrThrow(result.get()
				.asItem()) : compatDatagenOutput;
		}

		GeneratedCookingRecipeBuilder viaCooking(Supplier<? extends ItemLike> item) {
			return unlockedBy(item).viaCookingIngredient(() -> Ingredient.of(item.get()));
		}

		GeneratedCookingRecipeBuilder viaCookingTag(Supplier<TagKey<Item>> tag) {
			return unlockedByTag(tag).viaCookingIngredient(() -> Ingredient.of(tag.get()));
		}

		GeneratedCookingRecipeBuilder viaCookingIngredient(Supplier<Ingredient> ingredient) {
			return new GeneratedCookingRecipeBuilder(ingredient);
		}

		class GeneratedCookingRecipeBuilder {

			private Supplier<Ingredient> ingredient;
			private float exp;
			private int cookingTime;

			GeneratedCookingRecipeBuilder(Supplier<Ingredient> ingredient) {
				this.ingredient = ingredient;
				cookingTime = 200;
				exp = 0;
			}

			GeneratedCookingRecipeBuilder forDuration(int duration) {
				cookingTime = duration;
				return this;
			}

			GeneratedCookingRecipeBuilder rewardXP(float xp) {
				exp = xp;
				return this;
			}

			GeneratedRecipe inFurnace() {
				return inFurnace(b -> b);
			}

			GeneratedRecipe inFurnace(UnaryOperator<SimpleCookingRecipeBuilder> builder) {
				return create(RecipeSerializer.SMELTING_RECIPE, builder, SmeltingRecipe::new, 1);
			}

			GeneratedRecipe inSmoker() {
				return inSmoker(b -> b);
			}

			GeneratedRecipe inSmoker(UnaryOperator<SimpleCookingRecipeBuilder> builder) {
				create(RecipeSerializer.SMELTING_RECIPE, builder, SmeltingRecipe::new, 1);
				create(RecipeSerializer.CAMPFIRE_COOKING_RECIPE, builder, CampfireCookingRecipe::new, 3);
				return create(RecipeSerializer.SMOKING_RECIPE, builder, SmokingRecipe::new, .5f);
			}

			GeneratedRecipe inBlastFurnace() {
				return inBlastFurnace(b -> b);
			}

			GeneratedRecipe inBlastFurnace(UnaryOperator<SimpleCookingRecipeBuilder> builder) {
				create(RecipeSerializer.SMELTING_RECIPE, builder, SmeltingRecipe::new, 1);
				return create(RecipeSerializer.BLASTING_RECIPE, builder, BlastingRecipe::new, .5f);
			}

			private <T extends AbstractCookingRecipe> GeneratedRecipe create(RecipeSerializer<T> serializer,
																			 UnaryOperator<SimpleCookingRecipeBuilder> builder, AbstractCookingRecipe.Factory<T> factory, float cookingTimeModifier) {
				return register(recipeOutput -> {
					boolean isOtherMod = compatDatagenOutput != null;

					SimpleCookingRecipeBuilder b = builder.apply(SimpleCookingRecipeBuilder.generic(ingredient.get(),
						RecipeCategory.MISC, isOtherMod ? Items.DIRT : result.get(), exp,
						(int) (cookingTime * cookingTimeModifier), serializer, factory));
					if (unlockedBy != null)
						b.unlockedBy("has_item", inventoryTrigger(unlockedBy.get()));

					RecipeOutput conditionalOutput = recipeOutput.withConditions(recipeConditions.toArray(new ICondition[0]));

					b.save(
						isOtherMod ? new ModdedCookingRecipeOutput(conditionalOutput, compatDatagenOutput) : conditionalOutput,
						createSimpleLocation(RegisteredObjectsHelper.getKeyOrThrow(serializer).getPath())
					);
				});
			}
		}
	}

	@Override
	public String getName() {
		return "Create Train Parts' Standard Recipes";
	}

	public CreateTrainPartsStandardRecipeGen(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries, CreateTrainParts.MOD_ID);
	}

	@ParametersAreNonnullByDefault
	@MethodsReturnNonnullByDefault
	private static class ModdedCookingRecipeOutputShim implements Recipe<RecipeInput> {

		private static final Map<RecipeType<?>, Serializer> serializers = new ConcurrentHashMap<>();

		private final Recipe<?> wrapped;
		private final ResourceLocation overrideID;

		private ModdedCookingRecipeOutputShim(Recipe<?> wrapped, ResourceLocation overrideID) {
			this.wrapped = wrapped;
			this.overrideID = overrideID;
		}

		@Override
		public boolean matches(RecipeInput recipeInput, Level level) {
			throw new AssertionError("Only for datagen output");
		}

		@Override
		public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
			throw new AssertionError("Only for datagen output");
		}

		@Override
		public boolean canCraftInDimensions(int pWidth, int pHeight) {
			throw new AssertionError("Only for datagen output");
		}

		@Override
		public ItemStack getResultItem(HolderLookup.Provider registries) {
			throw new AssertionError("Only for datagen output");
		}

		@Override
		public RecipeSerializer<?> getSerializer() {
			return serializers.computeIfAbsent(
				getType(),
				t -> Serializer.create(wrapped)
			);
		}

		@Override
		public RecipeType<?> getType() {
			return wrapped.getType();
		}

		private record Serializer(
			MapCodec<Recipe<?>> wrappedCodec) implements RecipeSerializer<CreateTrainPartsStandardRecipeGen.ModdedCookingRecipeOutputShim> {
			private static Serializer create(Recipe<?> wrapped) {
				RecipeSerializer<?> wrappedSerializer = wrapped.getSerializer();
				@SuppressWarnings("unchecked")
				Serializer serializer = new Serializer((MapCodec<Recipe<?>>) wrappedSerializer.codec());

				// Need to do some registry injection to get the Recipe/Registry#byNameCodec to encode the right type for this
				// getResourceKey and getId
				// byValue and toId
				// Holder.Reference: key
				if (BuiltInRegistries.RECIPE_SERIALIZER instanceof MappedRegistryAccessor<?> mra) {
					@SuppressWarnings("unchecked")
					MappedRegistryAccessor<RecipeSerializer<?>> mra$ = (MappedRegistryAccessor<RecipeSerializer<?>>) mra;

					int wrappedId = mra$.getToId().getOrDefault(wrappedSerializer, -1);
					ResourceKey<RecipeSerializer<?>> wrappedKey = mra$.getByValue().get(wrappedSerializer).key();

					mra$.getToId().put(serializer, wrappedId);
					//noinspection DataFlowIssue - it is ok to pass null as the owner, because this is only being used for serialization
					mra$.getByValue().put(serializer, Holder.Reference.createStandAlone(null, wrappedKey));
				} else {
					throw new AssertionError("ModdedCookingRecipeOutputShim will not be able to" +
						" serialize without injecting into a registry. Expected" +
						" BuiltInRegistries.RECIPE_SERIALIZER to be of class MappedRegistry, is of class " +
						BuiltInRegistries.RECIPE_SERIALIZER.getClass()
					);
				}
				return serializer;
			}

			@Override
			public MapCodec<CreateTrainPartsStandardRecipeGen.ModdedCookingRecipeOutputShim> codec() {
				return RecordCodecBuilder.mapCodec(instance -> instance.group(
					wrappedCodec.forGetter(i -> i.wrapped),
					FakeItemStack.CODEC.fieldOf("result").forGetter(i -> new FakeItemStack(i.overrideID))
				).apply(instance, (wrappedRecipe, fakeItemStack) -> {
					throw new AssertionError("Only for datagen output");
				}));
			}

			@Override
			public StreamCodec<RegistryFriendlyByteBuf, CreateTrainPartsStandardRecipeGen.ModdedCookingRecipeOutputShim> streamCodec() {
				throw new AssertionError("Only for datagen output");
			}
		}

		private record FakeItemStack(ResourceLocation id) {
			public static Codec<FakeItemStack> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				ResourceLocation.CODEC.fieldOf("id").forGetter(FakeItemStack::id)
			).apply(instance, FakeItemStack::new));
		}
	}

	@ParametersAreNonnullByDefault
	@MethodsReturnNonnullByDefault
	private record ModdedCookingRecipeOutput(RecipeOutput wrapped,
											 ResourceLocation outputOverride) implements RecipeOutput {

		@Override
		public Advancement.Builder advancement() {
			return wrapped.advancement();
		}

		@Override
		public void accept(ResourceLocation id, Recipe<?> recipe, @Nullable AdvancementHolder advancement, ICondition... conditions) {
			wrapped.accept(id, new ModdedCookingRecipeOutputShim(recipe, outputOverride), advancement, conditions);
		}
	}
}
