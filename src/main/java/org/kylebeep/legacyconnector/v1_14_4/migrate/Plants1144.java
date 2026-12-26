package org.kylebeep.legacyconnector.v1_14_4.migrate;

import com.mojang.serialization.Codec;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import org.kylebeep.legacyconnector.v1_17_1.world.ConfiguredDecorator1171;
import org.kylebeep.legacyconnector.v1_17_1.world.Features1171;
import org.kylebeep.legacyconnector.v1_17_1.world.VanillaFeatures1171;

/**
 * The features 1.15 turned into configurations: until 1.14 each tree, flower, grass and block pile of the game was a {@code Feature} constant of its own,
 * most without a configuration. A read of one answers a stand-in that names the game's configured feature of today: configured (alone, in a
 * composite or in a random selector) it is that feature, so biomes get the game's own data; placed directly it places it.
 */
public final class Plants1144 {
    private Plants1144() {}

    /** 1.14's constants without a configuration, and the id of the configured feature that has their content now. */
    private static final Map<String, String> SAME = Map.ofEntries(
            Map.entry("NORMAL_TREE", "OAK"), Map.entry("FANCY_TREE", "FANCY_OAK"), Map.entry("BIRCH_TREE", "BIRCH"),
            Map.entry("SUPER_BIRCH_TREE", "SUPER_BIRCH_BEES_0002"), Map.entry("JUNGLE_TREE", "JUNGLE_TREE"), Map.entry("JUNGLE_GROUND_BUSH", "JUNGLE_BUSH"),
            Map.entry("PINE_TREE", "PINE"), Map.entry("SAVANNA_TREE", "ACACIA"), Map.entry("SPRUCE_TREE", "SPRUCE"), Map.entry("SWAMP_TREE", "SWAMP_OAK"),
            Map.entry("DARK_OAK_TREE", "DARK_OAK"), Map.entry("MEGA_JUNGLE_TREE", "MEGA_JUNGLE_TREE"), Map.entry("MEGA_PINE_TREE", "MEGA_PINE"),
            Map.entry("MEGA_SPRUCE_TREE", "MEGA_SPRUCE"),
            Map.entry("DEFAULT_FLOWER", "FLOWER_DEFAULT"), Map.entry("FOREST_FLOWER", "FLOWER_FLOWER_FOREST"), Map.entry("PLAIN_FLOWER", "FLOWER_PLAIN"),
            Map.entry("SWAMP_FLOWER", "FLOWER_SWAMP"), Map.entry("GENERAL_FOREST_FLOWER", "FOREST_FLOWERS"),
            Map.entry("JUNGLE_GRASS", "PATCH_GRASS_JUNGLE"), Map.entry("TAIGA_GRASS", "PATCH_TAIGA_GRASS"), Map.entry("CACTUS", "PATCH_CACTUS"),
            Map.entry("DEAD_BUSH", "PATCH_DEAD_BUSH"), Map.entry("HELL_FIRE", "PATCH_FIRE"), Map.entry("MELON", "PATCH_MELON"),
            Map.entry("PUMPKIN", "PATCH_PUMPKIN"), Map.entry("REED", "PATCH_SUGAR_CANE"), Map.entry("WATERLILY", "PATCH_WATERLILY"),
            Map.entry("SWEET_BERRY_BUSH", "PATCH_BERRY_BUSH"), Map.entry("HAY_PILE", "PILE_HAY"), Map.entry("SNOW_PILE", "PILE_SNOW"),
            Map.entry("ICE_PILE", "PILE_ICE"), Map.entry("MELON_PILE", "PILE_MELON"), Map.entry("PUMPKIN_PILE", "PILE_PUMPKIN"));

    /** Those that went down through air and leaves to the ground first; as in 1.15, which put them on the surface. */
    private static final java.util.Set<String> ON_SURFACE = java.util.Set.of("GRASS", "TAIGA_GRASS", "JUNGLE_GRASS", "DEAD_BUSH", "WATERLILY");

    /** Those that take a state: tries per patch. */
    private static final Map<String, Integer> OF_STATE = Map.of("GRASS", 128, "BUSH", 64, "DOUBLE_PLANT", 64);

    private static final Map<String, Feature<?>> MADE = new ConcurrentHashMap<>();

    /** A read of one of the constants. */
    public static Feature<?> feature(String name) {
        return MADE.computeIfAbsent(name, n -> org.kylebeep.legacyconnector.v1_20_1.migrate.StandInNames.named(n.endsWith("_FLOWER") ? new Flower(n) : new Plant(n), n.toLowerCase(java.util.Locale.ROOT))); // one stand-in per constant, whichever type it is read as
    }

    /** A read of one of the flower constants ({@code DEFAULT_FLOWER}, ...), typed as a flower feature. */
    public static FlowerFeature1144 flower(String name) {
        return (FlowerFeature1144) feature(name);
    }

    static ConfiguredFeature<?, ?> configured(String name, FeatureConfiguration config) {
        ConfiguredFeature<?, ?> made;
        if (name.equals("NETHER_SPRING")) {
            made = VanillaFeatures1171.field(config instanceof HellSpringConfiguration1144 spring && spring.insideRock ? "SPRING_CLOSED" : "SPRING_OPEN");
        } else if (OF_STATE.containsKey(name)) {
            BlockState state = config instanceof BlockStateConfiguration c ? c.state : Blocks.SHORT_GRASS.defaultBlockState();
            made = patch(state, OF_STATE.get(name));
        } else {
            made = VanillaFeatures1171.field(SAME.getOrDefault(name, name));
        }
        return ON_SURFACE.contains(name)
                ? Features1171.decorated(made, ConfiguredDecorator1171.of(HeightmapPlacement.onHeightmap(Heightmap.Types.WORLD_SURFACE_WG))) : made;
    }

    /** 1.14's plant loop: a plant in air up to 7 blocks aside and 3 up or down, where it can stay (a double plant in both halves). */
    private static ConfiguredFeature<?, ?> patch(BlockState state, int tries) {
        return new ConfiguredFeature<>(Feature.RANDOM_PATCH, new RandomPatchConfiguration(tries, 7, 3, PlacementUtils.filtered(Feature.SIMPLE_BLOCK,
                new SimpleBlockConfiguration(BlockStateProvider.simple(state)), BlockPredicate.ONLY_IN_AIR_PREDICATE)));
    }

    private static boolean place(String name, FeaturePlaceContext<?> context) {
        return configured(name, context.config()).place(context.level(), context.chunkGenerator(), context.random(), context.origin());
    }

    private static final class Plant extends Feature<FeatureConfiguration> implements Features1171.SelfConfigured {
        private final String name;

        @SuppressWarnings({"unchecked", "rawtypes"})
        Plant(String name) {
            super((Codec) NoneFeatureConfiguration.CODEC);
            this.name = name;
        }

        @Override
        public ConfiguredFeature<?, ?> configure(FeatureConfiguration config) {
            return Plants1144.configured(name, config);
        }

        @Override
        public boolean place(FeaturePlaceContext<FeatureConfiguration> context) {
            return Plants1144.place(name, context);
        }
    }

    private static final class Flower extends FlowerFeature1144 implements Features1171.SelfConfigured {
        private final String name;

        Flower(String name) {
            super(NoneFeatureConfiguration.CODEC);
            this.name = name;
        }

        @Override
        public ConfiguredFeature<?, ?> configured(FeatureConfiguration config) {
            return configure(config);
        }

        @Override
        public ConfiguredFeature<?, ?> configure(FeatureConfiguration config) {
            return Plants1144.configured(name, config);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            return Plants1144.place(name, context);
        }

        /** What bone meal asked the flower of the biome for. */
        @Override
        public BlockState getRandomFlower(Random random, BlockPos pos) {
            return switch (name) {
                case "SWAMP_FLOWER" -> Blocks.BLUE_ORCHID.defaultBlockState();
                case "GENERAL_FOREST_FLOWER" -> Blocks.LILY_OF_THE_VALLEY.defaultBlockState();
                default -> (random.nextFloat() > 2.0F / 3.0F ? Blocks.DANDELION : Blocks.POPPY).defaultBlockState();
            };
        }
    }
}
