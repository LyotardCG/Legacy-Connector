package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.levelgen.feature.configurations.BlockPileConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.HugeMushroomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SpringConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.RotatedBlockProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.WeightedStateProvider;
import net.minecraft.world.level.levelgen.feature.treedecorators.AlterGroundDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.BeehiveDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.CocoaDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TrunkVineDecorator;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.kylebeep.legacyconnector.v1_16_5.world.FeatureConfigs1165;
import org.kylebeep.legacyconnector.v1_16_5.world.ForestFlowers1165;
import org.kylebeep.legacyconnector.v1_16_5.world.PlainFlowers1165;
import org.kylebeep.legacyconnector.v1_17_1.world.BlockPlacer1171;
import org.kylebeep.legacyconnector.v1_17_1.world.ColumnPlacer1171;
import org.kylebeep.legacyconnector.v1_17_1.world.DoublePlantPlacer1171;
import org.kylebeep.legacyconnector.v1_17_1.world.RandomPatchConfiguration1171;
import org.kylebeep.legacyconnector.v1_17_1.world.SimpleBlockPlacer1171;
import org.kylebeep.legacyconnector.v1_17_1.world.WeightedStateProvider1171;

/**
 * 1.15's {@code BiomeDefaultFeatures.*_CONFIG}: the feature configurations of vanilla's trees, plants, piles and springs, which a mod names to place a
 * vanilla feature in its own biome or to grow a vanilla tree. 1.16 moved them into its configured features, 1.18 into data. Built on first read, one object
 * per name; the values are those of 1.15.2's bytecode, the saplings those Forge 31 set.
 */
public final class BiomeConfigs1152 {
    private static final Map<String, Object> MADE = new HashMap<>();

    private BiomeConfigs1152() {}

    @SuppressWarnings("unchecked")
    private static <T> T once(String name, Function<String, T> maker) {
        synchronized (MADE) {
            Object made = MADE.get(name);
            if (made == null) MADE.put(name, made = maker.apply(name));
            return (T) made;
        }
    }

    // ------------------------------------------------------------------ trees

    public static LegacySmallTree1152 smallTree(String name) {
        return once(name, BiomeConfigs1152::makeSmallTree);
    }

    public static LegacyMegaTree1152 megaTree(String name) {
        return once(name, BiomeConfigs1152::makeMegaTree);
    }

    /** {@code JUNGLE_BUSH_CONFIG}. */
    public static TreeConfiguration bush(String name) {
        return once(name, n -> {
            LegacyTreeBuilder1152 b = new LegacyTreeBuilder1152(simple(Blocks.JUNGLE_LOG), simple(Blocks.OAK_LEAVES)).baseHeight(4);
            b.sapling = Blocks.JUNGLE_SAPLING;
            return b.build();
        });
    }

    private static LegacySmallTree1152 makeSmallTree(String name) {
        LegacySmallTreeBuilder1152 b;
        if (name.startsWith("JUNGLE_TREE")) {
            b = small(Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES, Blocks.JUNGLE_SAPLING, TreeParts1152.blob(2, 0)).baseHeight(4).heightRandA(8).foliageHeight(3).ignoreVines();
            if (name.equals("JUNGLE_TREE_CONFIG")) b.decorators(List.of(new CocoaDecorator(0.2F), TrunkVineDecorator.INSTANCE, FeatureConfigs1165.leaveVine()));
        } else if (name.equals("PINE_TREE_CONFIG")) {
            b = small(Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES, Blocks.SPRUCE_SAPLING, TreeParts1152.pine(1, 0)).baseHeight(7).heightRandA(4).trunkTopOffset(1)
                    .foliageHeight(3).foliageHeightRandom(1).ignoreVines();
        } else if (name.equals("SPRUCE_TREE_CONFIG")) {
            b = small(Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES, Blocks.SPRUCE_SAPLING, TreeParts1152.spruce(2, 1)).baseHeight(6).heightRandA(3).trunkHeight(1)
                    .trunkHeightRandom(1).trunkTopOffsetRandom(2).ignoreVines();
        } else if (name.equals("ACACIA_TREE_CONFIG")) {
            b = small(Blocks.ACACIA_LOG, Blocks.ACACIA_LEAVES, Blocks.ACACIA_SAPLING, TreeParts1152.acacia(2, 0)).baseHeight(5).heightRandA(2).heightRandB(2)
                    .trunkHeight(0).ignoreVines();
        } else if (name.contains("BIRCH_TREE")) {
            b = small(Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES, Blocks.BIRCH_SAPLING, TreeParts1152.blob(2, 0)).baseHeight(5).heightRandA(2).foliageHeight(3).ignoreVines();
            if (name.startsWith("SUPER_")) b.heightRandB(6);
        } else if (name.equals("SWAMP_TREE_CONFIG")) {
            b = small(Blocks.OAK_LOG, Blocks.OAK_LEAVES, Blocks.OAK_SAPLING, TreeParts1152.blob(3, 0)).baseHeight(5).heightRandA(3).foliageHeight(3).maxWaterDepth(1)
                    .decorators(List.of(FeatureConfigs1165.leaveVine()));
        } else if (name.startsWith("FANCY_TREE")) {
            b = small(Blocks.OAK_LOG, Blocks.OAK_LEAVES, Blocks.OAK_SAPLING, TreeParts1152.blob(0, 0));
        } else {   // NORMAL_TREE
            b = small(Blocks.OAK_LOG, Blocks.OAK_LEAVES, Blocks.OAK_SAPLING, TreeParts1152.blob(2, 0)).baseHeight(4).heightRandA(2).foliageHeight(3).ignoreVines();
        }
        float bees = name.contains("BEES_0002") ? 0.002F : name.contains("BEES_002") ? 0.02F : name.contains("BEES_005") ? 0.05F : 0;
        if (bees > 0) b.decorators(List.of(new BeehiveDecorator(bees)));
        return b.build();
    }

    private static LegacySmallTreeBuilder1152 small(Block log, Block leaves, Block sapling, FoliagePlacer foliage) {
        LegacySmallTreeBuilder1152 b = new LegacySmallTreeBuilder1152(simple(log), simple(leaves), foliage);
        b.sapling = sapling;
        return b;
    }

    private static LegacyMegaTree1152 makeMegaTree(String name) {
        return switch (name) {
            case "DARK_OAK_TREE_CONFIG" -> mega(Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_LEAVES, Blocks.DARK_OAK_SAPLING).baseHeight(6).build();
            case "MEGA_JUNGLE_TREE_CONFIG" -> mega(Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES, Blocks.JUNGLE_SAPLING).baseHeight(10).heightInterval(20)
                    .decorators(List.<TreeDecorator>of(TrunkVineDecorator.INSTANCE, FeatureConfigs1165.leaveVine())).build();
            default -> mega(Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES, Blocks.SPRUCE_SAPLING).baseHeight(13).heightInterval(15)
                    .crownHeight(name.equals("MEGA_PINE_TREE_CONFIG") ? 3 : 13)
                    .decorators(List.<TreeDecorator>of(new AlterGroundDecorator(simple(Blocks.PODZOL)))).build();
        };
    }

    private static LegacyMegaTreeBuilder1152 mega(Block log, Block leaves, Block sapling) {
        LegacyMegaTreeBuilder1152 b = new LegacyMegaTreeBuilder1152(simple(log), simple(leaves));
        b.sapling = sapling;
        return b;
    }

    // ------------------------------------------------------------------ patches

    public static RandomPatchConfiguration1171 patch(String name) {
        return once(name, BiomeConfigs1152::makePatch);
    }

    private static RandomPatchConfiguration1171 makePatch(String name) {
        return switch (name) {
            // the same in 1.16
            case "DEFAULT_GRASS_CONFIG", "TAIGA_GRASS_CONFIG", "JUNGLE_GRASS_CONFIG", "DEFAULT_FLOWER_CONFIG", "DEAD_BUSH_CONFIG", "TALL_GRASS_CONFIG",
                    "SUGAR_CANE_CONFIG", "SWEET_BERRY_BUSH_CONFIG" -> FeatureConfigs1165.patch(name);
            case "GENERAL_FOREST_FLOWER_CONFIG" -> plants(simple(Blocks.LILY_OF_THE_VALLEY), 64).build();
            case "SwAMP_FLOWER_CONFIG" -> plants(simple(Blocks.BLUE_ORCHID), 64).build();
            case "PLAIN_FLOWER_CONFIG" -> plants(PlainFlowers1165.INSTANCE, 64).build();
            case "FOREST_FLOWER_CONFIG" -> plants(ForestFlowers1165.INSTANCE, 64).build();
            case "MELON_CONFIG" -> plants(simple(Blocks.MELON), 64).whitelist(Set.of(Blocks.GRASS_BLOCK)).canReplace().noProjection().build();
            case "PUMPKIN_CONFIG" -> plants(simple(Blocks.PUMPKIN), 64).whitelist(Set.of(Blocks.GRASS_BLOCK)).noProjection().build();
            case "HELL_FIRE_CONFIG" -> plants(simple(Blocks.FIRE), 64).whitelist(Set.of(Blocks.NETHERRACK)).noProjection().build();
            case "WATERLILLY_CONFIG" -> plants(simple(Blocks.LILY_PAD), 10).build();
            case "RED_MUSHROOM_CONFIG" -> plants(simple(Blocks.RED_MUSHROOM), 64).noProjection().build();
            case "BROWN_MUSHROOM_CONFIG" -> plants(simple(Blocks.BROWN_MUSHROOM), 64).noProjection().build();
            case "DOUBLE_LILAC_CONFIG" -> tall(Blocks.LILAC);
            case "DOUBLE_ROSE_BUSH_CONFIG" -> tall(Blocks.ROSE_BUSH);
            case "DOUBLE_PEONY_CONFIG" -> tall(Blocks.PEONY);
            case "SUNFLOWER_CONFIG" -> tall(Blocks.SUNFLOWER);
            case "LARGE_FERN_CONFIG" -> tall(Blocks.LARGE_FERN);
            case "CACTUS_CONFIG" -> patch(simple(Blocks.CACTUS), new ColumnPlacer1171(1, 2), 10).noProjection().build();
            default -> throw new IllegalArgumentException(name);
        };
    }

    private static RandomPatchConfiguration1171.GrassConfigurationBuilder patch(BlockStateProvider states, BlockPlacer1171 placer, int tries) {
        return new RandomPatchConfiguration1171.GrassConfigurationBuilder(states, placer).tries(tries);
    }

    private static RandomPatchConfiguration1171.GrassConfigurationBuilder plants(BlockStateProvider states, int tries) {
        return patch(states, SimpleBlockPlacer1171.INSTANCE, tries);
    }

    private static RandomPatchConfiguration1171 tall(Block plant) {
        return patch(simple(plant), DoublePlantPlacer1171.INSTANCE, 64).noProjection().build();
    }

    // ------------------------------------------------------------------ piles, springs, mushrooms

    public static BlockPileConfiguration pile(String name) {
        return once(name, n -> new BlockPileConfiguration(switch (n) {
            case "HAY_PILE_CONFIG" -> new RotatedBlockProvider(Blocks.HAY_BLOCK);
            case "SNOW_PILE_CONFIG" -> simple(Blocks.SNOW);
            case "MELON_PILE_CONFIG" -> simple(Blocks.MELON);
            case "PUMPKIN_PILE_CONFIG" -> weighted(Blocks.PUMPKIN, 19, Blocks.JACK_O_LANTERN, 1);
            default -> weighted(Blocks.BLUE_ICE, 1, Blocks.PACKED_ICE, 5);   // ICE_PILE_CONFIG
        }));
    }

    public static SpringConfiguration spring(String name) {
        return once(name, n -> switch (n) {
            case "WATER_SPRING_CONFIG" -> spring(Fluids.WATER, true, 4, 1, Blocks.STONE, Blocks.GRANITE, Blocks.DIORITE, Blocks.ANDESITE);
            case "OPEN_NETHER_SPRING_CONFIG" -> spring(Fluids.LAVA, false, 4, 1, Blocks.NETHERRACK);
            default -> FeatureConfigs1165.spring(n);   // LAVA_SPRING_CONFIG, CLOSED_NETHER_SPRING_CONFIG
        });
    }

    /** 1.14's {@code new SpringConfiguration(fluid)}: the feature itself asked for stone around it, with one open side. */
    public static SpringConfiguration stoneSpring(net.minecraft.world.level.material.FluidState fluid) {
        return new SpringConfiguration(fluid, true, 4, 1,
                HolderSet.direct(Block::builtInRegistryHolder, Blocks.STONE, Blocks.GRANITE, Blocks.DIORITE, Blocks.ANDESITE));
    }

    private static SpringConfiguration spring(Fluid fluid, boolean below, int rocks, int holes, Block... valid) {
        return new SpringConfiguration(fluid.defaultFluidState(), below, rocks, holes, HolderSet.direct(Block::builtInRegistryHolder, valid));
    }

    public static HugeMushroomFeatureConfiguration mushroom(String name) {
        return once(name, n -> {
            boolean red = n.equals("HUGE_RED_MUSHROOM_CONFIG");
            BlockStateProvider cap = BlockStateProvider.simple(red ? Blocks.RED_MUSHROOM_BLOCK.defaultBlockState().setValue(HugeMushroomBlock.DOWN, false)
                    : Blocks.BROWN_MUSHROOM_BLOCK.defaultBlockState().setValue(HugeMushroomBlock.UP, true).setValue(HugeMushroomBlock.DOWN, false));
            BlockStateProvider stem = BlockStateProvider.simple(Blocks.MUSHROOM_STEM.defaultBlockState().setValue(HugeMushroomBlock.UP, false)
                    .setValue(HugeMushroomBlock.DOWN, false));
            return new HugeMushroomFeatureConfiguration(cap, stem, red ? 2 : 3);
        });
    }

    private static BlockStateProvider simple(Block block) {
        return BlockStateProvider.simple(block);
    }

    private static WeightedStateProvider weighted(Block first, int firstWeight, Block second, int secondWeight) {
        return WeightedStateProvider1171.add(WeightedStateProvider1171.add(WeightedStateProvider1171.create(), first.defaultBlockState(), firstWeight),
                second.defaultBlockState(), secondWeight);
    }
}
