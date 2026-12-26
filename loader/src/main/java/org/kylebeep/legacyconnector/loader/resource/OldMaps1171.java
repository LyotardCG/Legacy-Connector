package org.kylebeep.legacyconnector.loader.resource;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Explorer maps in the loot of 1.13 to 1.17 jars: {@code minecraft:exploration_map} named a structure there, not a structure tag, so the function gets the
 * layer's name, whose runtime side ({@code v1_17_1.migrate.ExplorationMap1171}) reads it the old way.
 */
public final class OldMaps1171 {
    static final String FUNCTION = "legacyconnector:exploration_map_1171";
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private OldMaps1171() {}

    /** @param featureNames a 1.13 to 1.15 jar: Forge listed the registered structures by their feature names */
    public static Map<String, byte[]> convertAll(Map<String, byte[]> entries, boolean featureNames, DataConverter1201.Stats stats) {
        Map<String, byte[]> out = null;
        for (var e : entries.entrySet()) {
            String path = e.getKey();
            if (!path.startsWith("data/") || !path.endsWith(".json") || !path.contains("/loot_tables/")) continue;
            String text = new String(e.getValue(), StandardCharsets.UTF_8);
            if (!text.contains("exploration_map")) continue;
            JsonElement root;
            try {
                root = JsonParser.parseString(text);
            } catch (RuntimeException unreadable) {
                continue; // the game's own reader reports it
            }
            if (!rename(root, featureNames)) continue;
            if (out == null) out = new LinkedHashMap<>(entries);
            out.put(path, GSON.toJson(root).getBytes(StandardCharsets.UTF_8));
            stats.add("1171_exploration_map");
        }
        return out == null ? entries : out;
    }

    private static boolean rename(JsonElement e, boolean featureNames) {
        boolean changed = false;
        if (e.isJsonArray()) {
            for (JsonElement v : e.getAsJsonArray()) changed |= rename(v, featureNames);
        } else if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            for (var v : o.entrySet()) changed |= rename(v.getValue(), featureNames);
            if (o.get("function") != null && o.get("function").isJsonPrimitive()) {
                String function = o.get("function").getAsString();
                if (function.equals("exploration_map") || function.equals("minecraft:exploration_map")) {
                    o.addProperty("function", FUNCTION);
                    if (featureNames) o.addProperty("feature_names", true);
                    changed = true;
                }
            }
        }
        return changed;
    }
}
