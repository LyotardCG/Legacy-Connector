package org.kylebeep.legacyconnector.core.pack;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.Supplier;

/** Writes NeoForge data maps into the generated data pack, adding to a file another writer already put there (as {@code TagFiles} does for tags). */
public final class DataMapFiles {
    private DataMapFiles() {}

    /** Adds {@code values} (entry id to value) to {@code data/neoforge/data_maps/<map>.json}; the later writer's value of one entry stands. */
    public static void add(Map<String, Supplier<byte[]>> out, String map, Map<String, JsonElement> values) {
        if (values.isEmpty()) return;
        String file = "data/neoforge/data_maps/" + map + ".json";
        JsonObject json = null;
        Supplier<byte[]> existing = out.get(file);
        if (existing != null) json = JsonParser.parseString(new String(existing.get(), StandardCharsets.UTF_8)).getAsJsonObject();
        if (json == null) {
            json = new JsonObject();
            json.addProperty("replace", false);
            json.add("values", new JsonObject());
        }
        JsonObject all = json.getAsJsonObject("values");
        values.forEach(all::add);
        byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);
        out.put(file, () -> bytes);
    }
}
