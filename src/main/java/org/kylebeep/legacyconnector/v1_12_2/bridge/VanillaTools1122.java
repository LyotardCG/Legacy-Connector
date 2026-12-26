package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.util.HashMap;
import java.util.Map;

/**
 * The harvest tool and level Forge 1.12.2 gave vanilla blocks ({@code ForgeHooks.initTools}): the blocks each vanilla tool is effective on, at level 0,
 * then the levels of the ores. A vanilla block outside these lists names no tool (level -1), as there; mods can still set one.
 */
public final class VanillaTools1122 {
    private static final Map<String, String> TOOLS = new HashMap<>();
    private static final Map<String, Integer> LEVELS = new HashMap<>();

    static {
        put("pickaxe", 0, "activator_rail", "coal_ore", "cobblestone", "detector_rail", "diamond_block", "diamond_ore", "double_stone_slab", "golden_rail",
                "gold_block", "gold_ore", "ice", "iron_block", "iron_ore", "lapis_block", "lapis_ore", "lit_redstone_ore", "mossy_cobblestone", "netherrack",
                "packed_ice", "rail", "redstone_ore", "sandstone", "red_sandstone", "stone", "stone_slab", "stone_button", "stone_pressure_plate");
        put("shovel", 0, "clay", "dirt", "farmland", "grass", "gravel", "mycelium", "sand", "snow", "snow_layer", "soul_sand", "grass_path", "concrete_powder");
        put("axe", 0, "planks", "bookshelf", "log", "log2", "chest", "pumpkin", "lit_pumpkin", "melon_block", "ladder", "wooden_button", "wooden_pressure_plate");
        put("pickaxe", 3, "obsidian");
        put("pickaxe", 0, "enchanting_table", "quartz_ore");
        put("pickaxe", 2, "emerald_ore", "emerald_block", "diamond_ore", "diamond_block", "gold_ore", "gold_block", "redstone_ore", "lit_redstone_ore");
        put("pickaxe", 1, "iron_ore", "iron_block", "lapis_ore", "lapis_block");
    }

    private VanillaTools1122() {}

    private static void put(String tool, int level, String... blocks) {
        for (String b : blocks) {
            TOOLS.put(b, tool);
            LEVELS.put(b, level);
        }
    }

    /** The tool class of a vanilla block by its 1.12.2 registry path, or null. */
    public static String tool(String block) {
        return TOOLS.get(block);
    }

    /** Its harvest level, -1 without a tool. */
    public static int level(String block) {
        return LEVELS.getOrDefault(block, -1);
    }
}
