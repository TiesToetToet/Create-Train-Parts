package com.tiestoettoet.create_train_parts;

import com.simibubi.create.Create;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.util.entry.ItemProviderEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;
import it.unimi.dsi.fastutil.objects.*;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.apache.commons.lang3.mutable.MutableObject;
import org.jetbrains.annotations.ApiStatus;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.world.item.CreativeModeTab.TabVisibility;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.Comparator;

public class AllCreativeModeTabs {
    private static final DeferredRegister<CreativeModeTab> REGISTER = DeferredRegister
            .create(Registries.CREATIVE_MODE_TAB, CreateTrainParts.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> BASE_CREATIVE_TAB = REGISTER.register("base",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.create_train_parts.base"))
                    .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
                    .icon(() -> AllBlocks.CROSSING.asStack())
                    .displayItems(new RegistrateDisplayItemsGenerator(true, AllCreativeModeTabs.BASE_CREATIVE_TAB))
                    .build());

    @ApiStatus.Internal
    public static void register(IEventBus modEventBus) {
        REGISTER.register(modEventBus);
    }

    private static class RegistrateDisplayItemsGenerator implements CreativeModeTab.DisplayItemsGenerator {
        private static final Predicate<Item> IS_ITEM_3D_PREDICATE;

        static {
            MutableObject<Predicate<Item>> isItem3d = new MutableObject<>(item -> false);
            if (CatnipServices.PLATFORM.getEnv().isClient())
                isItem3d.setValue(makeClient3dItemPredicate());
            IS_ITEM_3D_PREDICATE = isItem3d.getValue();
        }

        @OnlyIn(Dist.CLIENT)
        private static Predicate<Item> makeClient3dItemPredicate() {
            return item -> {
                ItemRenderer itemRenderer = Minecraft.getInstance()
                        .getItemRenderer();
                BakedModel model = itemRenderer.getModel(new ItemStack(item), null, null, 0);
                return model.isGui3d();
            };
        }

        private final boolean addItems;
        private final DeferredHolder<CreativeModeTab, CreativeModeTab> tabFilter;

        public RegistrateDisplayItemsGenerator(boolean addItems,
                DeferredHolder<CreativeModeTab, CreativeModeTab> tabFilter) {
            this.addItems = addItems;
            this.tabFilter = null;
        }

        private static Predicate<Item> makeExclusionPredicate() {
            Set<Item> exclusions = new ReferenceOpenHashSet<>();
            // not in the tab
            exclusions.add(AllBlocks.JACOBS_BOGEY.asItem());
            return exclusions::contains;
        }

        private static List<ItemOrdering> makeOrderings() {
            List<ItemOrdering> orderings = new ReferenceArrayList<>();
            return orderings;
        }

        private static Function<Item, ItemStack> makeStackFunc() {
            Map<Item, Function<Item, ItemStack>> factories = new Reference2ReferenceOpenHashMap<>();
            return item -> {
                Function<Item, ItemStack> factory = factories.get(item);
                if (factory != null) {
                    return factory.apply(item);
                }
                return new ItemStack(item);
            };
        }

        private static Function<Item, CreativeModeTab.TabVisibility> makeVisibilityFunc() {
            Map<Item, CreativeModeTab.TabVisibility> visibilities = new Reference2ObjectOpenHashMap<>();
            return item -> {
                CreativeModeTab.TabVisibility visibility = visibilities.get(item);
                if (visibility != null) {
                    return visibility;
                }
                return CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS;
            };
        }

        @Override
        public void accept(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output) {
            Predicate<Item> exclusionPredicate = makeExclusionPredicate();
            List<ItemOrdering> orderings = makeOrderings();
            Function<Item, ItemStack> stackFunc = makeStackFunc();
            Function<Item, TabVisibility> visibilityFunc = makeVisibilityFunc();

            List<Item> items = new LinkedList<>();
//            if (addItems) {
//                items.addAll(collectItems(exclusionPredicate.or(IS_ITEM_3D_PREDICATE.negate())));
//            }
            items.addAll(collectBlocks(exclusionPredicate));
            // items that are not blocks, like catenary wire
            for (RegistryEntry<Item, Item> entry : CreateTrainParts.registrate().getAll(Registries.ITEM)) {
                Item item = entry.get();
                if (!(item instanceof BlockItem) && !exclusionPredicate.test(item))
                    items.add(item);
            }
//            if (addItems) {
//                items.addAll(collectItems(exclusionPredicate.or(IS_ITEM_3D_PREDICATE)));
//            }

            sortByGroup(items);
            applyOrderings(items, orderings);
            outputAll(output, items, stackFunc, visibilityFunc);
        }

        /**
         * The tab's order: by feature, and in each feature from the basic
         * variant to the special ones. An item matches the first entry its id
         * equals or starts with; anything not listed goes last, as registered.
         */
        private static final List<String> ORDER = List.of(
                // doors and steps on carriages
                "train_step_andesite", "train_step_brass", "train_step_copper", "train_step_train", "train_step_copycat",
                "train_slide_andesite", "train_slide_brass", "train_slide_copper", "train_slide_train", "train_slide_copycat",
                "glass_sliding_window", "andesite_sliding_window", "brass_sliding_window", "copper_sliding_window",
                "train_sliding_window", "copycat_sliding_window",
                "glass_sliding_hatch", "andesite_sliding_hatch", "brass_sliding_hatch", "copper_sliding_hatch",
                "train_sliding_hatch", "copycat_sliding_hatch",
                "copycat_door", "copycat_folding_door",
                // between and under carriages
                "bellow_1x2", "bellow_2x2", "bellow_2x3", "bellow_3x2", "bellow_3x3", "bellow_",
                "track_turntable",
                // by the track
                "crossing", "arm_extender", "pole",
                "sign_pole", "speed_sign",
                // overhead line
                "wooden_girder", "modern_catenary_connector", "wooden_catenary_connector",
                "catenary_wire", "power_cable", "catenary_generator",
                // electric trains
                "modern_pantograph", "wooden_pantograph", "train_accumulator");

        private static int groupIndex(Item item) {
            String path = BuiltInRegistries.ITEM.getKey(item).getPath();
            for (int i = 0; i < ORDER.size(); i++)
                if (path.equals(ORDER.get(i)))
                    return i;
            for (int i = 0; i < ORDER.size(); i++)
                if (path.startsWith(ORDER.get(i)))
                    return i;
            return ORDER.size();
        }

        /** Stable, so items in the same place keep their registration order. */
        private static void sortByGroup(List<Item> items) {
            items.sort(Comparator.comparingInt(RegistrateDisplayItemsGenerator::groupIndex));
        }

        private List<Item> collectBlocks(Predicate<Item> exclusionPredicate) {
            List<Item> items = new ReferenceArrayList<>();
            for (RegistryEntry<Block, Block> entry : CreateTrainParts.registrate().getAll(Registries.BLOCK)) {
//                if (!CreateRegistrate.isInCreativeTab(entry, tabFilter))
////                    System.out.println("Skipping block not in creative tab: " + entry.getId());
//                    continue;
                Item item = entry.get()
                        .asItem();
                if (item == Items.AIR)
                    continue;
                if (!exclusionPredicate.test(item)) {
//                    System.out.println("Excluding item: " + item);
                    items.add(item);
                }
            }
            items = new ReferenceArrayList<>(new ReferenceLinkedOpenHashSet<>(items));
            return items;
        }

        private static void applyOrderings(List<Item> items, List<ItemOrdering> orderings) {
            for (ItemOrdering ordering : orderings) {
                int anchorIndex = items.indexOf(ordering.anchor());
                if (anchorIndex != -1) {
                    Item item = ordering.item();
                    int itemIndex = items.indexOf(item);
                    if (itemIndex != -1) {
                        items.remove(itemIndex);
                        if (itemIndex < anchorIndex) {
                            anchorIndex--;
                        }
                    }
                    if (ordering.type() == ItemOrdering.Type.AFTER) {
                        items.add(anchorIndex + 1, item);
                    } else {
                        items.add(anchorIndex, item);
                    }
                }
            }
        }

        private static void outputAll(CreativeModeTab.Output output, List<Item> items, Function<Item, ItemStack> stackFunc, Function<Item, TabVisibility> visibilityFunc) {
            for (Item item : items) {
                output.accept(stackFunc.apply(item), visibilityFunc.apply(item));
            }
        }

        private record ItemOrdering(Item item, Item anchor, Type type) {
            public static ItemOrdering before(Item item, Item anchor) {
                return new ItemOrdering(item, anchor, Type.BEFORE);
            }

            public static ItemOrdering after(Item item, Item anchor) {
                return new ItemOrdering(item, anchor, Type.AFTER);
            }

            public enum Type {
                BEFORE,
                AFTER;
            }
        }

        // ...existing code...

    }
}
