package org.kylebeep.legacyconnector.loader.resource;

import java.util.Map;
import java.util.Set;

/**
 * The vanilla biome ids older versions knew and 1.21.1 does not: 1.18 renamed some (their successor) and removed others (merged into their neighbours
 * by the new terrain). One table for every place that meets such an id: the data converters (location predicates in loot tables and advancements)
 * and, through {@code core.VanillaBiomeIds}, the runtime layers (biome modifiers and lookups by name of 1.16 and later mods).
 */
public final class VanillaBiomes {
    private VanillaBiomes() {
    }

    /** Vanilla biomes 1.18 renamed: their 1.21.1 id. */
    private static final Map<String, String> RENAMED = Map.ofEntries(Map.entry("minecraft:mountains", "minecraft:windswept_hills"),
            Map.entry("minecraft:snowy_tundra", "minecraft:snowy_plains"), Map.entry("minecraft:jungle_edge", "minecraft:sparse_jungle"),
            Map.entry("minecraft:giant_tree_taiga", "minecraft:old_growth_pine_taiga"), Map.entry("minecraft:giant_spruce_taiga", "minecraft:old_growth_spruce_taiga"),
            Map.entry("minecraft:wooded_mountains", "minecraft:windswept_forest"), Map.entry("minecraft:gravelly_mountains", "minecraft:windswept_gravelly_hills"),
            Map.entry("minecraft:shattered_savanna", "minecraft:windswept_savanna"), Map.entry("minecraft:wooded_badlands_plateau", "minecraft:wooded_badlands"),
            Map.entry("minecraft:tall_birch_forest", "minecraft:old_growth_birch_forest"), Map.entry("minecraft:stone_shore", "minecraft:stony_shore"),
            Map.entry("minecraft:nether", "minecraft:nether_wastes"));
    /** Vanilla biomes 1.18 removed without a successor (merged into their neighbours by the new terrain). */
    private static final Set<String> REMOVED = Set.of("minecraft:deep_warm_ocean", "minecraft:mountain_edge", "minecraft:desert_hills", "minecraft:wooded_hills",
            "minecraft:taiga_hills", "minecraft:jungle_hills", "minecraft:birch_forest_hills", "minecraft:dark_forest_hills", "minecraft:snowy_taiga_hills",
            "minecraft:giant_tree_taiga_hills", "minecraft:giant_spruce_taiga_hills", "minecraft:tall_birch_hills", "minecraft:badlands_plateau",
            "minecraft:desert_lakes", "minecraft:snowy_mountains", "minecraft:swamp_hills", "minecraft:taiga_mountains", "minecraft:snowy_taiga_mountains",
            "minecraft:modified_jungle", "minecraft:modified_jungle_edge", "minecraft:modified_badlands_plateau", "minecraft:modified_wooded_badlands_plateau",
            "minecraft:modified_gravelly_mountains", "minecraft:shattered_savanna_plateau", "minecraft:bamboo_jungle_hills", "minecraft:mushroom_field_shore");

    /** Minecraft 1.21.1's biomes. */
    private static final Set<String> CURRENT = Set.of("badlands", "bamboo_jungle", "basalt_deltas", "beach", "birch_forest", "cherry_grove",
            "cold_ocean", "crimson_forest", "dark_forest", "deep_cold_ocean", "deep_dark", "deep_frozen_ocean", "deep_lukewarm_ocean", "deep_ocean",
            "desert", "dripstone_caves", "end_barrens", "end_highlands", "end_midlands", "eroded_badlands", "flower_forest", "forest", "frozen_ocean",
            "frozen_peaks", "frozen_river", "grove", "ice_spikes", "jagged_peaks", "jungle", "lukewarm_ocean", "lush_caves", "mangrove_swamp",
            "meadow", "mushroom_fields", "nether_wastes", "ocean", "old_growth_birch_forest", "old_growth_pine_taiga", "old_growth_spruce_taiga",
            "plains", "river", "savanna", "savanna_plateau", "small_end_islands", "snowy_beach", "snowy_plains", "snowy_slopes", "snowy_taiga",
            "soul_sand_valley", "sparse_jungle", "stony_peaks", "stony_shore", "sunflower_plains", "swamp", "taiga", "the_end", "the_void",
            "warm_ocean", "warped_forest", "windswept_forest", "windswept_gravelly_hills", "windswept_hills", "windswept_savanna", "wooded_badlands");

    /**
     * The 1.21.1 id of a vanilla biome id ({@code "minecraft:mountains"} is {@code "minecraft:windswept_hills"}), null for one 1.21.1 removed without a
     * successor or any other vanilla name 1.21.1 lacks, and the id itself for any other (a current vanilla biome or a mod's).
     */
    public static String current(String id) {
        if (id == null) return null;
        String full = id.indexOf(':') < 0 ? "minecraft:" + id : id;
        if (REMOVED.contains(full)) return null;
        String renamed = RENAMED.get(full);
        if (renamed != null) return renamed;
        // any other vanilla name 1.21.1 does not have (older or mistyped): no biome, as a removed one
        if (full.startsWith("minecraft:") && !CURRENT.contains(full.substring("minecraft:".length()))) return null;
        return id;
    }

    private static final Map<String, String> OLD = RENAMED.entrySet().stream()
            .collect(java.util.stream.Collectors.toUnmodifiableMap(Map.Entry::getValue, Map.Entry::getKey));

    /**
     * The name a vanilla biome had before 1.18 ({@code "minecraft:windswept_hills"} was {@code "minecraft:mountains"}), the id itself for any other.
     * The Nether's biome was renamed earlier, by 1.16: {@code nether} asks for the name of 1.14 and 1.15.
     */
    public static String old(String id, boolean nether) {
        if (id == null || !nether && id.equals("minecraft:nether_wastes")) return id;
        return OLD.getOrDefault(id, id);
    }
}
