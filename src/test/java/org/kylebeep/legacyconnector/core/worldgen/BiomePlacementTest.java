package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.datafixers.util.Pair;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import org.junit.jupiter.api.Test;

class BiomePlacementTest {
    private static final ResourceKey<Biome> PLAINS =
            ResourceKey.create(Registries.BIOME, ResourceLocation.withDefaultNamespace("plains"));
    private static final ResourceKey<Biome> FOREST =
            ResourceKey.create(Registries.BIOME, ResourceLocation.withDefaultNamespace("forest"));
    private static final ResourceKey<Biome> LEGACY_PLAINS =
            ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("test", "legacy_plains"));

    private static Climate.ParameterPoint point(long humidityMin, long humidityMax) {
        Climate.Parameter zero = new Climate.Parameter(0, 0);
        return new Climate.ParameterPoint(zero, new Climate.Parameter(humidityMin, humidityMax),
                zero, zero, zero, zero, 0L);
    }

    private static List<Pair<Climate.ParameterPoint, String>> base() {
        return List.of(
                Pair.of(point(-100, 100), "minecraft:plains"),
                Pair.of(point(-100, 100), "minecraft:forest"));
    }

    private static Map<String, ResourceKey<Biome>> keyMap() {
        return Map.of("minecraft:plains", PLAINS, "minecraft:forest", FOREST);
    }

    @Test
    void regionsGiveEveryBiomeOfAnAnalogWholeParameterPoints() {
        var a = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("test", "a"));
        var b = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("test", "b"));
        var entries = List.of(new BiomePlacement.Entry(a, PLAINS, 10), new BiomePlacement.Entry(b, PLAINS, 10));
        int count = BiomePlacement.regionCount(entries);
        assertEquals(2, count);
        var seen = new java.util.HashSet<String>();
        for (int i = 0; i < count; i++) {
            var region = BiomePlacement.region(base(), entries, i, count, keyMap()::get, key -> key.location().toString(), 1.0);
            assertEquals(2, region.size());
            assertEquals(base().get(0).getFirst(), region.get(0).getFirst(), "climate intervals are not cut");
            assertEquals("minecraft:forest", region.get(1).getSecond());
            seen.add(region.get(0).getSecond());
        }
        assertEquals(java.util.Set.of("test:a", "test:b"), seen);
    }

    private static Climate.ParameterPoint eroded(long erosionMin, long erosionMax) {
        Climate.Parameter zero = new Climate.Parameter(0, 0);
        return new Climate.ParameterPoint(zero, new Climate.Parameter(-100, 100), zero, new Climate.Parameter(erosionMin, erosionMax), zero, zero, 0L);
    }

    /** Loss row 103: a legacy biome's hill variant takes the biome's points on hilly terrain (erosion bands 1 and 2), the biome keeps the rest. */
    @Test
    void aHillVariantTakesTheHillyPointsOfItsBiome() {
        var hill = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("test", "legacy_hills"));
        List<Pair<Climate.ParameterPoint, String>> base = List.of(
                Pair.of(eroded(-7800, -3750), "minecraft:plains"),  // band 1
                Pair.of(eroded(-3750, -2225), "minecraft:plains"),  // band 2
                Pair.of(eroded(-10000, -7800), "minecraft:plains"), // band 0: peaks
                Pair.of(eroded(500, 4500), "minecraft:plains"));    // band 4: flat
        var entries = List.of(new BiomePlacement.Entry(LEGACY_PLAINS, PLAINS, 10).withHill(hill));
        var region = BiomePlacement.region(base, entries, 0, 1, keyMap()::get, key -> key.location().toString(), 1.0);
        assertEquals(List.of("test:legacy_hills", "test:legacy_hills", "test:legacy_plains", "test:legacy_plains"),
                region.stream().map(Pair::getSecond).toList());
        var plain = BiomePlacement.region(base, List.of(new BiomePlacement.Entry(LEGACY_PLAINS, PLAINS, 10)), 0, 1, keyMap()::get,
                key -> key.location().toString(), 1.0);
        assertTrue(plain.stream().allMatch(p -> p.getSecond().equals("test:legacy_plains")), "no variant: the biome keeps every point");
    }

    @Test
    void regionWeightsFollowTheBiomesWeights() {
        var one = new BiomePlacement.Entry(LEGACY_PLAINS, PLAINS, 10);
        assertEquals(List.of(3), java.util.Arrays.stream(BiomePlacement.regionWeights(List.of(one), 1.0)).boxed().toList());
        var three = java.util.Collections.nCopies(3, new BiomePlacement.Entry(LEGACY_PLAINS, PLAINS, 10));
        assertEquals(List.of(4, 3, 3), java.util.Arrays.stream(BiomePlacement.regionWeights(three, 1.0)).boxed().toList());
        assertEquals(List.of(4, 4, 4), java.util.Arrays.stream(BiomePlacement.regionWeights(three, 10.0)).boxed().toList(), "at most 12 in total");
    }
}
