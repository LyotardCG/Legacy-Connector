package org.kylebeep.legacyconnector.loader.resource;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Configured structures a 1.16/1.17 data pack defines itself ({@code worldgen/configured_structure_feature}) and its biomes start ({@code starts}). Up to
 * 1.17 the biome said which structures it had and the structure feature's spacing was a noise setting; since 1.18.2 the structure names its biomes and a
 * structure set places it. For each such structure this writes, before {@link Data1182} makes a structure of it:
 * <ul>
 *   <li>its {@code biomes}: the tag {@code <ns>:has_structure/<name>} of every biome of the jar that starts it, also the jar's copies of vanilla biomes
 *       (which {@link Worldgen1165} then reduces to their additions);</li>
 *   <li>for vanilla's jigsaw features, a structure set with the grid 1.17 gave the feature. Structures of one feature share a set, as they shared the
 *       feature's grid: a chunk of the grid held one of them. (Where a biome starts two of them 1.17 took the first, a set picks one at random.)</li>
 * </ul>
 * A structure of a mod's own feature is placed by the set the layer makes from the spacing the mod registers in code.
 */
final class OldStarts1171 {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private OldStarts1171() {}

    /** 1.17's grid of the vanilla features {@link Data1182} can carry: spacing, separation, salt. */
    private static final Map<String, int[]> GRIDS = Map.of("village", new int[] {32, 8, 10387312}, "pillager_outpost", new int[] {32, 8, 165745296},
            "bastion_remnant", new int[] {27, 4, 30084232});

    static Map<String, byte[]> apply(Map<String, byte[]> entries, DataConverter1201.Stats stats) {
        Map<String, JsonArray> biomes = new TreeMap<>();
        for (var e : entries.entrySet()) {
            String biome = idOf(e.getKey(), "worldgen/biome");
            if (biome == null) continue;
            JsonObject o = parse(e.getValue());
            if (o == null || !(o.get("starts") instanceof JsonArray starts)) continue;
            String id = VanillaBiomes.current(biome);
            if (id == null) continue;
            for (JsonElement s : starts) {
                if (!s.isJsonPrimitive()) continue;
                String structure = withNamespace(s.getAsString());
                if (!entries.containsKey(path(structure, "worldgen/configured_structure_feature"))) continue;
                // not required: a biome left out at load (a part 1.21.1 cannot read) must not void the others
                JsonObject value = new JsonObject();
                value.addProperty("id", id);
                value.addProperty("required", false);
                JsonArray list = biomes.computeIfAbsent(structure, k -> new JsonArray());
                if (!list.contains(value)) list.add(value);
            }
        }
        if (biomes.isEmpty()) return entries;
        Map<String, byte[]> out = new LinkedHashMap<>(entries);
        Map<String, JsonArray> sets = new TreeMap<>();
        for (var b : biomes.entrySet()) {
            String structure = b.getKey();
            String file = path(structure, "worldgen/configured_structure_feature");
            JsonObject o = parse(entries.get(file));
            if (o == null || o.has("biomes")) continue;
            int colon = structure.indexOf(':');
            String tag = structure.substring(0, colon) + ":has_structure/" + structure.substring(colon + 1);
            String tagFile = path(tag, "tags/worldgen/biome");
            JsonObject t = parse(out.get(tagFile));
            if (t == null) t = new JsonObject();
            JsonArray values = t.get("values") instanceof JsonArray v ? v : new JsonArray();
            for (JsonElement v : b.getValue()) if (!values.contains(v)) values.add(v);
            t.add("values", values);
            out.put(tagFile, json(t));
            o.addProperty("biomes", "#" + tag);
            String type = o.get("type") != null && o.get("type").isJsonPrimitive() ? withNamespace(o.get("type").getAsString()) : "";
            String feature = type.startsWith("minecraft:") ? type.substring("minecraft:".length()) : "";
            if (GRIDS.containsKey(feature)) {
                // 1.17 fitted the terrain to these features' pieces (NOISE_AFFECTING_FEATURES), a field of the structure since 1.18.2
                if (!feature.equals("bastion_remnant")) o.addProperty("adapt_noise", true);
                JsonObject entry = new JsonObject();
                entry.addProperty("structure", structure);
                entry.addProperty("weight", 1);
                sets.computeIfAbsent(feature, k -> new JsonArray()).add(entry);
            }
            out.put(file, json(o));
            stats.add("1171_structure_biomes_from_starts");
        }
        for (var s : sets.entrySet()) {
            JsonObject placement = new JsonObject();
            placement.addProperty("type", "minecraft:random_spread");
            int[] grid = GRIDS.get(s.getKey());
            placement.addProperty("spacing", grid[0]);
            placement.addProperty("separation", grid[1]);
            placement.addProperty("salt", grid[2]);
            // 1.17's own checks in the feature's code: one outpost chunk in five, three bastion chunks in five (the others held a fortress)
            if (s.getKey().equals("pillager_outpost")) {
                placement.addProperty("frequency", 0.2);
                placement.addProperty("frequency_reduction_method", "legacy_type_1");
            } else if (s.getKey().equals("bastion_remnant")) {
                placement.addProperty("frequency", 0.6);
            }
            JsonObject set = new JsonObject();
            set.add("structures", s.getValue());
            set.add("placement", placement);
            String first = s.getValue().get(0).getAsJsonObject().get("structure").getAsString();
            out.putIfAbsent(path(first + "_" + s.getKey() + "_1171", "worldgen/structure_set"), json(set));
            stats.add("1171_structure_set");
        }
        return out;
    }

    private static String idOf(String path, String dir) {
        if (!path.startsWith("data/") || !path.endsWith(".json")) return null;
        int slash = path.indexOf('/', 5);
        if (slash < 0 || !path.startsWith(dir + "/", slash + 1)) return null;
        return path.substring(5, slash) + ":" + path.substring(slash + dir.length() + 2, path.length() - 5);
    }

    private static String path(String id, String dir) {
        int colon = id.indexOf(':');
        return "data/" + id.substring(0, colon) + "/" + dir + "/" + id.substring(colon + 1) + ".json";
    }

    private static String withNamespace(String id) {
        return id.indexOf(':') < 0 ? "minecraft:" + id : id;
    }

    private static JsonObject parse(byte[] data) {
        if (data == null) return null;
        try {
            JsonElement e = JsonParser.parseString(new String(data, StandardCharsets.UTF_8));
            return e.isJsonObject() ? e.getAsJsonObject() : null;
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private static byte[] json(JsonElement e) {
        return GSON.toJson(e).getBytes(StandardCharsets.UTF_8);
    }
}
