package org.kylebeep.legacyconnector.v1_12_2.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * One variant of a 1.12 blockstate file as the game read it: a variant written out under its full name ({@code "orient=n": {...}}), or, in a
 * Forge blockstate ({@code forge_marker}), put together from the {@code defaults} and the entry of each property ({@code "orient": {"n": {...}}}).
 */
public final class LegacyVariants1122 {
    private LegacyVariants1122() {}

    /** The variant's model, rotation, textures and custom data in one object, or null when the file has no such variant. */
    public static JsonObject resolve(JsonObject file, String wanted) {
        if (file == null || !file.has("variants") || !file.get("variants").isJsonObject()) return null;
        JsonObject variants = file.getAsJsonObject("variants");
        JsonObject defaults = file.has("defaults") && file.get("defaults").isJsonObject() ? file.getAsJsonObject("defaults") : null;
        JsonObject out = new JsonObject();
        if (defaults != null) merge(out, defaults);
        JsonObject whole = first(variants.get(wanted));
        if (whole == null && wanted.equals("normal")) whole = first(variants.get(""));
        boolean found = whole != null;
        if (file.has("forge_marker")) {
            // Forge takes what the full name says first, then the properties by name, then the defaults: the last merged wins here
            var pairs = new java.util.TreeMap<String, String>();
            for (String pair : wanted.split(",")) {
                int eq = pair.indexOf('=');
                if (eq > 0) pairs.put(pair.substring(0, eq), pair.substring(eq + 1));
            }
            for (var pair : pairs.descendingMap().entrySet()) {
                JsonElement values = variants.get(pair.getKey());
                if (values == null || !values.isJsonObject()) continue;
                JsonObject part = first(values.getAsJsonObject().get(pair.getValue()));
                if (part == null) continue;
                merge(out, part);
                found = true;
            }
        }
        if (whole != null) merge(out, whole);
        return found ? out : null;
    }

    /** The object itself, or the first of a weighted list. */
    private static JsonObject first(JsonElement element) {
        while (element != null && element.isJsonArray()) element = element.getAsJsonArray().isEmpty() ? null : element.getAsJsonArray().get(0);
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
    }

    private static void merge(JsonObject out, JsonObject part) {
        // x, y and "transform" are one thing in Forge, the variant's state: a part that names one of them replaces all three
        if (part.has("x") || part.has("y") || part.has("transform")) for (String key : new String[] {"x", "y", "transform"}) out.remove(key);
        for (var e : part.entrySet()) {
            if ((e.getKey().equals("textures") || e.getKey().equals("custom")) && e.getValue().isJsonObject()) {
                JsonObject map = out.has(e.getKey()) ? out.getAsJsonObject(e.getKey()) : new JsonObject();
                for (var entry : e.getValue().getAsJsonObject().entrySet()) map.add(entry.getKey(), entry.getValue());
                out.add(e.getKey(), map);
            } else {
                out.add(e.getKey(), e.getValue());
            }
        }
    }
}
