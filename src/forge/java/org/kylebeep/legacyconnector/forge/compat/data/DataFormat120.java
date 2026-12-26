package org.kylebeep.legacyconnector.forge.compat.data;

import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/**
 * The layer generates data in the NeoForge 1.21.1 layout; Forge 1.20.1 reads other folders and type ids and silently skips the rest.
 * This turns a generated data file map into the 1.20.1 layout (plural folders, forge/ instead of neoforge/, forge: type ids).
 */
public final class DataFormat120 {
    private DataFormat120() {}

    // folder right under data/<ns>/: 1.21 singular -> 1.20.1 plural
    private static final String[][] FOLDERS = {
            {"recipe/", "recipes/"}, {"loot_table/", "loot_tables/"}, {"advancement/", "advancements/"},
            {"structure/", "structures/"}, {"function/", "functions/"}, {"predicate/", "predicates/"},
            {"item_modifier/", "item_modifiers/"}, {"tags/block/", "tags/blocks/"}, {"tags/item/", "tags/items/"},
            {"tags/fluid/", "tags/fluids/"}, {"tags/entity_type/", "tags/entity_types/"}, {"tags/game_event/", "tags/game_events/"},
            {"tags/function/", "tags/functions/"}, {"neoforge/", "forge/"}};
    private static final String[] TYPES = {"add_features", "remove_features", "add_spawns", "remove_spawns", "any", "compound", "false"};

    /** data/ns/recipe/x.json -> data/ns/recipes/x.json, data/ns/neoforge/biome_modifier/... -> data/ns/forge/biome_modifier/... */
    public static String path(String path) {
        if (!path.startsWith("data/")) return path;
        int ns = path.indexOf('/', 5);
        if (ns < 0) return path;
        String head = path.substring(0, ns + 1), rest = path.substring(ns + 1);
        if (head.equals("data/neoforge/")) return "data/forge/" + rest; // global loot modifiers list
        for (String[] f : FOLDERS) if (rest.startsWith(f[0])) return head + f[1] + rest.substring(f[0].length());
        return path;
    }

    /** neoforge: type ids of biome modifiers, holder sets and ingredients -> their forge: names. */
    public static byte[] content(byte[] json) {
        String s = new String(json, StandardCharsets.UTF_8);
        if (!s.contains("\"neoforge:")) return json;
        s = s.replace("\"neoforge:conditions\"", "\"conditions\""); // a disabled recipe
        for (String t : TYPES) s = s.replace("\"neoforge:" + t + "\"", "\"forge:" + t + "\"");
        return s.getBytes(StandardCharsets.UTF_8);
    }

    /** Rewrites a whole generated server-data file map in place. */
    public static void apply(Map<String, Supplier<byte[]>> files) {
        Map<String, Supplier<byte[]>> out = new TreeMap<>();
        files.forEach((p, data) -> {
            if (p.contains("/tags/enchantment/")) return; // 1.20.1 has no enchantment tags (enchanting table/loot use the enchantment's own flags)
            String np = path(p);
            Supplier<byte[]> nd = p.endsWith(".json") ? () -> content(data.get()) : data;
            out.merge(np, nd, (a, b) -> a);
        });
        files.clear();
        files.putAll(out);
    }

    /** A recipe result as 1.20.1 reads it (CraftingHelper.getItemStack): item, count, nbt. */
    public static JsonObject result(ItemStack stack) {
        JsonObject o = new JsonObject();
        o.addProperty("item", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        if (stack.getCount() != 1) o.addProperty("count", stack.getCount());
        if (stack.hasTag()) o.addProperty("nbt", stack.getTag().toString());
        return o;
    }

    static {
        // self-check of the path mapping
        assert path("data/a/recipe/b.json").equals("data/a/recipes/b.json");
        assert path("data/a/tags/item/c.json").equals("data/a/tags/items/c.json");
        assert path("data/a/neoforge/biome_modifier/d.json").equals("data/a/forge/biome_modifier/d.json");
        assert path("data/neoforge/loot_modifiers/global_loot_modifiers.json").equals("data/forge/loot_modifiers/global_loot_modifiers.json");
        assert path("data/a/tags/worldgen/biome/e.json").equals("data/a/tags/worldgen/biome/e.json");
    }
}
