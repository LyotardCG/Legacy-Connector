package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.FunctionUserBuilder;
import net.minecraft.world.level.storage.loot.predicates.ConditionUserBuilder;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;

/**
 * The static loot table helpers of Minecraft 1.18.2/1.19.2's {@code BlockLoot} (forward stage C, mc-calls.tsv), which 1.19.3 turned into instance methods of
 * {@code BlockLootSubProvider}. Run-time code builds tables with them (a library writing the loot tables of a dynamic resource pack); data generation is
 * removed before this matters ({@code Datagen1201}, which lets these calls through). Each helper asks one sub-provider that generates nothing. The
 * enchantment conditions (silk touch, fortune) look their enchantments up in the running server's registries, or in the vanilla ones before a server runs.
 */
public final class BlockLoot1192 {
    private BlockLoot1192() {}

    /** A sub-provider that only lends its helpers. */
    private static final class Helpers extends BlockLootSubProvider {
        Helpers(HolderLookup.Provider registries) {
            super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
        }

        @Override
        protected void generate() {}

        public LootTable.Builder bridge$createSingleItemTable(ItemLike item) {
            return createSingleItemTable(item);
        }
        public LootTable.Builder bridge$createSingleItemTable(ItemLike item, NumberProvider count) {
            return createSingleItemTable(item, count);
        }
        public LootTable.Builder bridge$createSelfDropDispatchTable(Block block, LootItemCondition.Builder condition, LootPoolEntryContainer.Builder<?> alternative) {
            return createSelfDropDispatchTable(block, condition, alternative);
        }
        public LootTable.Builder bridge$createSilkTouchDispatchTable(Block block, LootPoolEntryContainer.Builder<?> alternative) {
            return createSilkTouchDispatchTable(block, alternative);
        }
        public LootTable.Builder bridge$createShearsDispatchTable(Block block, LootPoolEntryContainer.Builder<?> alternative) {
            return createShearsDispatchTable(block, alternative);
        }
        public LootTable.Builder bridge$createSilkTouchOrShearsDispatchTable(Block block, LootPoolEntryContainer.Builder<?> alternative) {
            return createSilkTouchOrShearsDispatchTable(block, alternative);
        }
        public LootTable.Builder bridge$createSingleItemTableWithSilkTouch(Block block, ItemLike item) {
            return createSingleItemTableWithSilkTouch(block, item);
        }
        public LootTable.Builder bridge$createSingleItemTableWithSilkTouch(Block block, ItemLike item, NumberProvider count) {
            return createSingleItemTableWithSilkTouch(block, item, count);
        }
        public LootTable.Builder bridge$createSilkTouchOnlyTable(ItemLike item) {
            return createSilkTouchOnlyTable(item);
        }
        public LootTable.Builder bridge$createPotFlowerItemTable(ItemLike item) {
            return createPotFlowerItemTable(item);
        }
        public LootTable.Builder bridge$createSlabItemTable(Block block) {
            return createSlabItemTable(block);
        }
        public LootTable.Builder bridge$createNameableBlockEntityTable(Block block) {
            return createNameableBlockEntityTable(block);
        }
        public LootTable.Builder bridge$createOreDrop(Block block, Item item) {
            return createOreDrop(block, item);
        }
        public LootTable.Builder bridge$createShearsOnlyDrop(ItemLike item) {
            return createShearsOnlyDrop(item);
        }
        public LootTable.Builder bridge$createLeavesDrops(Block leaves, Block sapling, float... chances) {
            return createLeavesDrops(leaves, sapling, chances);
        }
        public LootTable.Builder bridge$createOakLeavesDrops(Block leaves, Block sapling, float... chances) {
            return createOakLeavesDrops(leaves, sapling, chances);
        }
        public LootTable.Builder bridge$createCropDrops(Block crop, Item grown, Item seed, LootItemCondition.Builder mature) {
            return createCropDrops(crop, grown, seed, mature);
        }
        public LootTable.Builder bridge$createDoorTable(Block door) {
            return createDoorTable(door);
        }
        public LootTable.Builder bridge$createDoublePlantShearsDrop(Block plant) {
            return createDoublePlantShearsDrop(plant);
        }
        public LootTable.Builder bridge$createCandleDrops(Block candle) {
            return createCandleDrops(candle);
        }
        public LootTable.Builder bridge$createCandleCakeDrops(Block cake) {
            return createCandleCakeDrops(cake);
        }
        @SuppressWarnings({"unchecked", "rawtypes"})
        public FunctionUserBuilder bridge$applyExplosionDecay(ItemLike item, FunctionUserBuilder builder) {
            return (FunctionUserBuilder) applyExplosionDecay(item, builder);
        }
        @SuppressWarnings({"unchecked", "rawtypes"})
        public ConditionUserBuilder bridge$applyExplosionCondition(ItemLike item, ConditionUserBuilder builder) {
            return (ConditionUserBuilder) applyExplosionCondition(item, builder);
        }
    }

    private static volatile Helpers serverHelpers;
    private static volatile Object serverKey;
    private static volatile Helpers vanillaHelpers;

    private static Helpers helpers() {
        net.minecraft.server.MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            HolderLookup.Provider access = server.registryAccess();
            Helpers h = serverHelpers;
            if (h == null || serverKey != access) {
                h = new Helpers(access);
                serverHelpers = h;
                serverKey = access;
            }
            return h;
        }
        Helpers h = vanillaHelpers;
        if (h == null) {
            synchronized (BlockLoot1192.class) {
                h = vanillaHelpers;
                if (h == null) vanillaHelpers = h = new Helpers(net.minecraft.data.registries.VanillaRegistries.createLookup());
            }
        }
        return h;
    }

    public static LootTable.Builder createSingleItemTable(ItemLike item) {
        return helpers().bridge$createSingleItemTable(item);
    }

    public static LootTable.Builder createSingleItemTable(ItemLike item, NumberProvider count) {
        return helpers().bridge$createSingleItemTable(item, count);
    }

    public static LootTable.Builder createSelfDropDispatchTable(Block block, LootItemCondition.Builder condition, LootPoolEntryContainer.Builder<?> alternative) {
        return helpers().bridge$createSelfDropDispatchTable(block, condition, alternative);
    }

    public static LootTable.Builder createSilkTouchDispatchTable(Block block, LootPoolEntryContainer.Builder<?> alternative) {
        return helpers().bridge$createSilkTouchDispatchTable(block, alternative);
    }

    public static LootTable.Builder createShearsDispatchTable(Block block, LootPoolEntryContainer.Builder<?> alternative) {
        return helpers().bridge$createShearsDispatchTable(block, alternative);
    }

    public static LootTable.Builder createSilkTouchOrShearsDispatchTable(Block block, LootPoolEntryContainer.Builder<?> alternative) {
        return helpers().bridge$createSilkTouchOrShearsDispatchTable(block, alternative);
    }

    public static LootTable.Builder createSingleItemTableWithSilkTouch(Block block, ItemLike item) {
        return helpers().bridge$createSingleItemTableWithSilkTouch(block, item);
    }

    public static LootTable.Builder createSingleItemTableWithSilkTouch(Block block, ItemLike item, NumberProvider count) {
        return helpers().bridge$createSingleItemTableWithSilkTouch(block, item, count);
    }

    public static LootTable.Builder createSilkTouchOnlyTable(ItemLike item) {
        return helpers().bridge$createSilkTouchOnlyTable(item);
    }

    public static LootTable.Builder createPotFlowerItemTable(ItemLike item) {
        return helpers().bridge$createPotFlowerItemTable(item);
    }

    public static LootTable.Builder createSlabItemTable(Block block) {
        return helpers().bridge$createSlabItemTable(block);
    }

    public static LootTable.Builder createNameableBlockEntityTable(Block block) {
        return helpers().bridge$createNameableBlockEntityTable(block);
    }

    public static LootTable.Builder createOreDrop(Block block, Item item) {
        return helpers().bridge$createOreDrop(block, item);
    }

    public static LootTable.Builder createShearsOnlyDrop(ItemLike item) {
        return helpers().bridge$createShearsOnlyDrop(item);
    }

    public static LootTable.Builder createLeavesDrops(Block leaves, Block sapling, float... chances) {
        return helpers().bridge$createLeavesDrops(leaves, sapling, chances);
    }

    public static LootTable.Builder createOakLeavesDrops(Block leaves, Block sapling, float... chances) {
        return helpers().bridge$createOakLeavesDrops(leaves, sapling, chances);
    }

    public static LootTable.Builder createCropDrops(Block crop, Item grown, Item seed, LootItemCondition.Builder mature) {
        return helpers().bridge$createCropDrops(crop, grown, seed, mature);
    }

    public static LootTable.Builder createDoorTable(Block door) {
        return helpers().bridge$createDoorTable(door);
    }

    public static LootTable.Builder createDoublePlantShearsDrop(Block plant) {
        return helpers().bridge$createDoublePlantShearsDrop(plant);
    }

    public static LootTable.Builder createCandleDrops(Block candle) {
        return helpers().bridge$createCandleDrops(candle);
    }

    public static LootTable.Builder createCandleCakeDrops(Block cake) {
        return helpers().bridge$createCandleCakeDrops(cake);
    }

    public static LootTable.Builder noDrop() {
        return BlockLootSubProvider.noDrop();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static FunctionUserBuilder applyExplosionDecay(ItemLike item, FunctionUserBuilder builder) {
        return helpers().bridge$applyExplosionDecay(item, builder);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static ConditionUserBuilder applyExplosionCondition(ItemLike item, ConditionUserBuilder builder) {
        return helpers().bridge$applyExplosionCondition(item, builder);
    }

}
