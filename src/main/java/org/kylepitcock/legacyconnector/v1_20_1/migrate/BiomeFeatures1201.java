package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * {@code BiomeGenerationSettings.features()} for legacy callers. Up to 1.20.1 the list was a Guava {@code ImmutableList} (or a mutable list a mod put
 * there), and mods that add features at server start test for exactly that: an immutable list is replaced through an accessor by a mutable copy, then
 * edited (Oh The Biomes You'll Go's global features). In 1.21.1 a biome modifier rebuilds the list with {@code Stream.toList()}, unmodifiable but no
 * {@code ImmutableList}, so the edit threw. Such a list reads as an {@code ImmutableList} copy (same features), so the mod takes its own copy path.
 */
public final class BiomeFeatures1201 {
    private BiomeFeatures1201() {}

    public static List<HolderSet<PlacedFeature>> features(BiomeGenerationSettings settings) {
        List<HolderSet<PlacedFeature>> list = settings.features();
        if (list instanceof ImmutableList || list instanceof ArrayList || list instanceof LinkedList) return list;
        return ImmutableList.copyOf(list);
    }
}
