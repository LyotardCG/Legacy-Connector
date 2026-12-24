package org.kylepitcock.legacyconnector.v1_16_5.world;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import org.kylepitcock.legacyconnector.v1_17_1.world.DecoratedFeature1171;

/**
 * 1.16's reads of a biome's generation settings: lists of suppliers (a biome made in code kept its builder's lists), where 1.21.1 answers holder sets.
 * Mods copied a game biome's carvers and features into their own builder ({@code settings.getCarvers(step).forEach(...)},
 * {@code settings.features().get(step).forEach(...)}), so each element is a supplier of the 1.16 value: the configured carver, and for a feature the
 * 1.16 configured feature its placement is the decoration of ({@code DecoratedFeature1171}; the biome check every biome feature has in 1.18 is left out,
 * as {@code Features1171.placed} adds it again). The lists are new and mutable, as 1.16's were.
 */
public final class GenerationSettings1165 {
    private GenerationSettings1165() {
    }

    /** 1.16 {@code getCarvers(step)}: {@code List<Supplier<ConfiguredWorldCarver<?>>>}. */
    public static Iterable<?> carvers(BiomeGenerationSettings settings, GenerationStep.Carving step) {
        List<Supplier<ConfiguredWorldCarver<?>>> out = new ArrayList<>();
        for (Holder<ConfiguredWorldCarver<?>> carver : settings.getCarvers(step)) out.add(carver::value);
        return out;
    }

    /** {@link #carvers} for the call as 1.16 declared it (a {@code List}). */
    public static List<?> carverList(BiomeGenerationSettings settings, GenerationStep.Carving step) {
        return (List<?>) carvers(settings, step);
    }

    /** 1.16 {@code features()}: per decoration step, {@code List<Supplier<ConfiguredFeature<?, ?>>>}. */
    public static List<?> features(BiomeGenerationSettings settings) {
        List<List<Supplier<ConfiguredFeature<?, ?>>>> out = new ArrayList<>();
        for (HolderSet<PlacedFeature> step : settings.features()) {
            List<Supplier<ConfiguredFeature<?, ?>>> list = new ArrayList<>();
            for (Holder<PlacedFeature> feature : step) list.add(() -> legacyFeature(feature.value()));
            out.add(list);
        }
        return out;
    }

    /** 1.16/1.17 {@code weightedConfiguredFeature.feature}: a supplier of the configured feature the entry's placed feature was made of. */
    public static Supplier<ConfiguredFeature<?, ?>> weightedFeature(net.minecraft.world.level.levelgen.feature.WeightedPlacedFeature entry) {
        return () -> legacyFeature(entry.feature.value());
    }

    /**
     * A placed feature as the 1.16 configured feature it was: the feature, decorated with its placement (the biome check left out). A configured feature
     * of the game's stays the reference by its id ({@code BuiltinRegistries1192.reference}), so a biome holding the copy is written naming it.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static ConfiguredFeature<?, ?> legacyFeature(PlacedFeature placed) {
        List<PlacementModifier> modifiers = new ArrayList<>();
        for (PlacementModifier m : placed.placement()) if (!(m instanceof BiomeFilter)) modifiers.add(m);
        Holder<ConfiguredFeature<?, ?>> inner = placed.feature();
        var key = inner.unwrapKey();
        if (key.isPresent()) {
            try {
                Holder reference = org.kylepitcock.legacyconnector.v1_19_2.migrate.BuiltinRegistries1192.reference((net.minecraft.resources.ResourceKey) key.get());
                if (reference != null) inner = reference;
            } catch (RuntimeException e) {
                // not a configured feature the layer knows by id: the holder as it is
            }
        }
        return new ConfiguredFeature<>(DecoratedFeature1171.INSTANCE, new DecoratedFeature1171.Config(inner, List.copyOf(modifiers)));
    }
}
