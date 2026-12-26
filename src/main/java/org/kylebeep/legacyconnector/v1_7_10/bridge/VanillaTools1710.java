package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.util.HashMap;
import java.util.Map;

/**
 * The harvest tool and level Forge 1.7.10 gave the vanilla blocks its tools are effective on ({@code ForgeHooks.initTools}). Mods ask while they load,
 * before the modern block tags are bound. A block outside the lists named no tool there.
 */
public final class VanillaTools1710 {
    private record Tool(String name, int level) {}

    private static final Map<String, Tool> TOOLS = new HashMap<>();

    static {
        put("pickaxe", 0, "activator_rail", "coal_ore", "cobblestone", "detector_rail", "double_stone_slab", "golden_rail", "ice", "mossy_cobblestone",
                "netherrack", "quartz_ore", "rail", "sandstone", "stone", "stone_slab");
        put("pickaxe", 1, "iron_block", "iron_ore", "lapis_block", "lapis_ore");
        put("pickaxe", 2, "diamond_block", "diamond_ore", "emerald_block", "emerald_ore", "gold_block", "gold_ore", "lit_redstone_ore", "redstone_ore");
        put("pickaxe", 3, "obsidian");
        put("shovel", 0, "clay", "dirt", "farmland", "grass", "gravel", "mycelium", "sand", "snow", "snow_layer", "soul_sand");
        put("axe", 0, "bookshelf", "chest", "lit_pumpkin", "log", "log2", "planks", "pumpkin");
    }

    private VanillaTools1710() {}

    private static void put(String tool, int level, String... blocks) {
        for (String b : blocks) TOOLS.put(b, new Tool(tool, level));
    }

    private static Tool of(String legacyName) {
        return TOOLS.get(legacyName.startsWith("minecraft:") ? legacyName.substring("minecraft:".length()) : legacyName);
    }

    /** The tool class of a vanilla block by its 1.7.10 name, or null. */
    public static String tool(String legacyName) {
        Tool tool = of(legacyName);
        return tool == null ? null : tool.name;
    }

    /** Its harvest level, -1 without a tool. */
    public static int level(String legacyName) {
        Tool tool = of(legacyName);
        return tool == null ? -1 : tool.level;
    }
}
