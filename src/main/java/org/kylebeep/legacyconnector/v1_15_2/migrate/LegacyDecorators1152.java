package org.kylebeep.legacyconnector.v1_15_2.migrate;

import com.mojang.serialization.Dynamic;
import java.util.function.Function;
import org.kylebeep.legacyconnector.v1_17_1.world.DecoratorConfiguration1171;

/**
 * The decorator classes of 1.13 to 1.15 that 1.16 removed, for a mod that makes one itself ({@code new CountRange()}) instead of reading the constant of
 * {@code FeatureDecorator}, keeps one in a field of its class, or extends one. Each places as the constant of its kind ({@link LegacyDecorator1152}).
 * 1.13's constructors took nothing, 1.14 and 1.15's the configuration's deserializer.
 */
public final class LegacyDecorators1152 {
    private LegacyDecorators1152() {}

    public static class CountHeight64 extends LegacyDecorator1152 {
        public CountHeight64() {
            super("COUNT_HEIGHT_64");
        }

        public CountHeight64(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("COUNT_HEIGHT_64", deserializer);
        }
    }

    public static class CountHeightmap extends LegacyDecorator1152 {
        public CountHeightmap() {
            super("COUNT_HEIGHTMAP");
        }

        public CountHeightmap(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("COUNT_HEIGHTMAP", deserializer);
        }
    }

    public static class ForestRock extends LegacyDecorator1152 {
        public ForestRock() {
            super("FOREST_ROCK");
        }

        public ForestRock(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("FOREST_ROCK", deserializer);
        }
    }

    public static class ChanceHeightmap extends LegacyDecorator1152 {
        public ChanceHeightmap() {
            super("CHANCE_HEIGHTMAP");
        }

        public ChanceHeightmap(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("CHANCE_HEIGHTMAP", deserializer);
        }
    }

    public static class CountChanceHeightmap extends LegacyDecorator1152 {
        public CountChanceHeightmap() {
            super("COUNT_CHANCE_HEIGHTMAP");
        }

        public CountChanceHeightmap(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("COUNT_CHANCE_HEIGHTMAP", deserializer);
        }
    }

    public static class CountExtraHeightmap extends LegacyDecorator1152 {
        public CountExtraHeightmap() {
            super("COUNT_EXTRA_HEIGHTMAP");
        }

        public CountExtraHeightmap(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("COUNT_EXTRA_HEIGHTMAP", deserializer);
        }
    }

    public static class ChanceRange extends LegacyDecorator1152 {
        public ChanceRange() {
            super("CHANCE_RANGE");
        }

        public ChanceRange(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("CHANCE_RANGE", deserializer);
        }
    }

    public static class ChorusPlant extends LegacyDecorator1152 {
        public ChorusPlant() {
            super("CHORUS_PLANT");
        }

        public ChorusPlant(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("CHORUS_PLANT", deserializer);
        }
    }

    public static class CountRange extends LegacyDecorator1152 {
        public CountRange() {
            super("COUNT_RANGE");
        }

        public CountRange(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("COUNT_RANGE", deserializer);
        }
    }

    public static class CountDepthAverage extends LegacyDecorator1152 {
        public CountDepthAverage() {
            super("COUNT_DEPTH_AVERAGE");
        }

        public CountDepthAverage(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("COUNT_DEPTH_AVERAGE", deserializer);
        }
    }

    public static class Dungeons extends LegacyDecorator1152 {
        public Dungeons() {
            super("DUNGEONS");
        }

        public Dungeons(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("DUNGEONS", deserializer);
        }
    }

    public static class EndIsland extends LegacyDecorator1152 {
        public EndIsland() {
            super("END_ISLAND");
        }

        public EndIsland(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("END_ISLAND", deserializer);
        }
    }

    public static class CountBiasedRange extends LegacyDecorator1152 {
        public CountBiasedRange() {
            super("COUNT_BIASED_RANGE");
        }

        public CountBiasedRange(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("COUNT_BIASED_RANGE", deserializer);
        }
    }

    public static class CountVeryBiasedRange extends LegacyDecorator1152 {
        public CountVeryBiasedRange() {
            super("COUNT_VERY_BIASED_RANGE");
        }

        public CountVeryBiasedRange(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("COUNT_VERY_BIASED_RANGE", deserializer);
        }
    }

    public static class HellFire extends LegacyDecorator1152 {
        public HellFire() {
            super("HELL_FIRE");
        }

        public HellFire(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("HELL_FIRE", deserializer);
        }
    }

    public static class LightGemChance extends LegacyDecorator1152 {
        public LightGemChance() {
            super("LIGHT_GEM_CHANCE");
        }

        public LightGemChance(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("LIGHT_GEM_CHANCE", deserializer);
        }
    }

    public static class RandomCountRange extends LegacyDecorator1152 {
        public RandomCountRange() {
            super("RANDOM_COUNT_RANGE");
        }

        public RandomCountRange(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("RANDOM_COUNT_RANGE", deserializer);
        }
    }

    public static class CountHeightmap32 extends LegacyDecorator1152 {
        public CountHeightmap32() {
            super("COUNT_HEIGHTMAP_32");
        }

        public CountHeightmap32(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("COUNT_HEIGHTMAP_32", deserializer);
        }
    }

    public static class NoiseHeightmap32 extends LegacyDecorator1152 {
        public NoiseHeightmap32() {
            super("NOISE_HEIGHTMAP_32");
        }

        public NoiseHeightmap32(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("NOISE_HEIGHTMAP_32", deserializer);
        }
    }

    public static class TopSolidHeightmapRange extends LegacyDecorator1152 {
        public TopSolidHeightmapRange() {
            super("TOP_SOLID_HEIGHTMAP_RANGE");
        }

        public TopSolidHeightmapRange(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("TOP_SOLID_HEIGHTMAP_RANGE", deserializer);
        }
    }

    public static class ChanceTopSolidHeightmap extends LegacyDecorator1152 {
        public ChanceTopSolidHeightmap() {
            super("CHANCE_TOP_SOLID_HEIGHTMAP");
        }

        public ChanceTopSolidHeightmap(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("CHANCE_TOP_SOLID_HEIGHTMAP", deserializer);
        }
    }

    public static class TopSolidHeightmapNoiseBiased extends LegacyDecorator1152 {
        public TopSolidHeightmapNoiseBiased() {
            super("TOP_SOLID_HEIGHTMAP_NOISE_BIASED");
        }

        public TopSolidHeightmapNoiseBiased(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("TOP_SOLID_HEIGHTMAP_NOISE_BIASED", deserializer);
        }
    }

    public static class CountHeightmapDouble extends LegacyDecorator1152 {
        public CountHeightmapDouble() {
            super("COUNT_HEIGHTMAP_DOUBLE");
        }

        public CountHeightmapDouble(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("COUNT_HEIGHTMAP_DOUBLE", deserializer);
        }
    }

    public static class ChanceHeightmapDouble extends LegacyDecorator1152 {
        public ChanceHeightmapDouble() {
            super("CHANCE_HEIGHTMAP_DOUBLE");
        }

        public ChanceHeightmapDouble(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("CHANCE_HEIGHTMAP_DOUBLE", deserializer);
        }
    }

    public static class CountChanceHeightmapDouble extends LegacyDecorator1152 {
        public CountChanceHeightmapDouble() {
            super("COUNT_CHANCE_HEIGHTMAP_DOUBLE");
        }

        public CountChanceHeightmapDouble(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("COUNT_CHANCE_HEIGHTMAP_DOUBLE", deserializer);
        }
    }

    public static class NoiseHeightmapDouble extends LegacyDecorator1152 {
        public NoiseHeightmapDouble() {
            super("NOISE_HEIGHTMAP_DOUBLE");
        }

        public NoiseHeightmapDouble(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("NOISE_HEIGHTMAP_DOUBLE", deserializer);
        }
    }

    public static class ChancePassthrough extends LegacyDecorator1152 {
        public ChancePassthrough() {
            super("CHANCE_PASSTHROUGH");
        }

        public ChancePassthrough(Function<Dynamic<?>, ? extends DecoratorConfiguration1171> deserializer) {
            super("CHANCE_PASSTHROUGH", deserializer);
        }
    }
}
