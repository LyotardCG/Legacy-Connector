package org.kylebeep.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_17_1.world.Features1171;
import org.kylebeep.legacyconnector.v1_19_2.migrate.Worldgen1192;

/** 1.16's {@code BiomeGenerationSettings.features} as a mod's accessor reads and writes it when a server starts. */
class FeatureSteps1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static ConfiguredFeature<?, ?> ore(int size) {
        return new ConfiguredFeature<>(Feature.ORE, new OreConfiguration(Worldgen1192.naturalStone(), Blocks.STONE.defaultBlockState(), size));
    }

    /** What Oh The Biomes You'll Go does for each feature: mutable copies through the accessor, steps padded, the supplier added. */
    private static void add(BiomeGenerationSettings settings, GenerationStep.Decoration step, ConfiguredFeature<?, ?> feature) {
        FeatureSteps1165.set(settings, new ArrayList<>(FeatureSteps1165.get(settings)));
        List<List<Supplier<ConfiguredFeature<?, ?>>>> features = FeatureSteps1165.get(settings);
        while (features.size() <= step.ordinal()) features.add(new ArrayList<>());
        features.get(step.ordinal()).add(() -> feature);
    }

    @Test
    void aFeatureAddedThroughTheFieldGeneratesInTheBiome() {
        PlacedFeature old = Features1171.placed(ore(2)).value();
        BiomeGenerationSettings settings = new BiomeGenerationSettings.PlainBuilder()
                .addFeature(GenerationStep.Decoration.UNDERGROUND_ORES, net.minecraft.core.Holder.direct(old)).build();
        assertTrue(settings.hasFeature(old));
        ConfiguredFeature<?, ?> added = ore(5);
        add(settings, GenerationStep.Decoration.VEGETAL_DECORATION, added);
        assertEquals(GenerationStep.Decoration.VEGETAL_DECORATION.ordinal() + 1, settings.features().size());
        assertSame(old, settings.features().get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal()).get(0).value(), "what was there keeps its placed feature");
        PlacedFeature now = settings.features().get(GenerationStep.Decoration.VEGETAL_DECORATION.ordinal()).get(0).value();
        assertSame(added, now.feature().value());
        assertTrue(settings.hasFeature(now) && settings.hasFeature(old), "1.21.1's own set of the biome's features follows");
        // a later change of the step keeps the feature it was
        add(settings, GenerationStep.Decoration.VEGETAL_DECORATION, ore(6));
        assertEquals(2, settings.features().get(GenerationStep.Decoration.VEGETAL_DECORATION.ordinal()).size());
        // a read as 1.16 gave it, and a removal
        List<Supplier<ConfiguredFeature<?, ?>>> step = FeatureSteps1165.get(settings).get(GenerationStep.Decoration.VEGETAL_DECORATION.ordinal());
        step.removeIf(s -> true);
        assertEquals(0, settings.features().get(GenerationStep.Decoration.VEGETAL_DECORATION.ordinal()).size());
    }

    @Test
    void biomesListingTheSameFeaturesInAnotherOrderStillSort() {
        ConfiguredFeature<?, ?> a = ore(3), b = ore(4);
        BiomeGenerationSettings one = new BiomeGenerationSettings.PlainBuilder().build(), two = new BiomeGenerationSettings.PlainBuilder().build();
        GenerationStep.Decoration step = GenerationStep.Decoration.UNDERGROUND_ORES;
        add(one, step, a);
        add(one, step, b);
        add(two, step, b);
        add(two, step, a);
        assertNotEquals(one.features().get(step.ordinal()).get(0).value(), two.features().get(step.ordinal()).get(1).value());
        var sorted = net.minecraft.world.level.biome.FeatureSorter.buildFeaturesPerStep(List.of(one, two), BiomeGenerationSettings::features, true);
        assertEquals(4, sorted.get(step.ordinal()).features().size());
    }

    @Test
    void aFeatureThatCannotBePlacedIsLeftOut() {
        BiomeGenerationSettings settings = new BiomeGenerationSettings.PlainBuilder().build();
        add(settings, GenerationStep.Decoration.UNDERGROUND_ORES, null);
        add(settings, GenerationStep.Decoration.UNDERGROUND_ORES, ore(3));
        assertEquals(1, settings.features().get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal()).size());
    }
}
