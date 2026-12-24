package org.kylepitcock.legacyconnector.loader.resource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.Map;

/**
 * A 1.18.2 {@code noise_settings} as 1.21.1 reads it. 1.18.2 already had the noise router, but kept part of the terrain in the {@code noise} object
 * ({@code sampling}, {@code top_slide}, {@code bottom_slide}, {@code terrain_shaper}), which its density functions {@code slide} and
 * {@code old_blended_noise} read from the settings; 1.19 moved both into the functions' own parameters and added {@code spawn_target}. Exact:
 * <ul>
 *   <li>{@code spawn_target}: 1.18.2 searched every dimension's spawn with the overworld's target ({@code OverworldBiomeBuilder.spawnTarget()}).</li>
 *   <li>{@code slide}: 1.18.2's top and bottom slide over the file's cells, as 1.21's lerp on clamped y gradients
 *       (runtime {@code Noise1182.slide} for the settings built in code).</li>
 *   <li>{@code old_blended_noise} without parameters: the file's sampling, scaled per cell as 1.18.2's {@code BlendedNoise} sampled it.</li>
 * </ul>
 * Not converted (counted, {@code noise_settings_1182_spline}): {@code terrain_shaper_spline}, which read the file's terrain shaper.
 */
final class NoiseSettings1182 {
    private NoiseSettings1182() {}

    /** True for a 1.18.2 noise settings object: a noise router and no spawn target. */
    static boolean is1182(JsonObject o) {
        return o.has("noise_router") && !o.has("spawn_target") && o.get("noise") instanceof JsonObject;
    }

    /** Converts in place; answers whether a function was left as it was (a terrain shaper spline). */
    static boolean convert(JsonObject o) {
        JsonObject noise = o.getAsJsonObject("noise");
        o.add("spawn_target", overworldSpawnTarget());
        Cells cells = new Cells(noise);
        boolean[] spline = {false};
        JsonElement router = o.get("noise_router");
        o.add("noise_router", rewrite(router, cells, spline));
        // the 1.18.2 keys 1.21.1 no longer reads
        noise.remove("sampling");
        noise.remove("top_slide");
        noise.remove("bottom_slide");
        noise.remove("terrain_shaper");
        noise.remove("island_noise_override");
        noise.remove("amplified");
        return spline[0];
    }

    private record Cells(int minY, int height, int cellWidth, int cellHeight, JsonObject sampling, JsonObject top, JsonObject bottom) {
        Cells(JsonObject noise) {
            this(intOf(noise, "min_y", 0), intOf(noise, "height", 256), 4 * intOf(noise, "size_horizontal", 1), 4 * intOf(noise, "size_vertical", 2),
                    noise.get("sampling") instanceof JsonObject s ? s : new JsonObject(),
                    noise.get("top_slide") instanceof JsonObject t ? t : null, noise.get("bottom_slide") instanceof JsonObject b ? b : null);
        }
    }

    private static JsonElement rewrite(JsonElement e, Cells cells, boolean[] spline) {
        if (e instanceof JsonArray a) {
            JsonArray out = new JsonArray();
            for (JsonElement x : a) out.add(rewrite(x, cells, spline));
            return out;
        }
        if (!(e instanceof JsonObject o)) return e;
        JsonObject copy = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : o.entrySet()) copy.add(entry.getKey(), rewrite(entry.getValue(), cells, spline));
        String type = o.get("type") instanceof JsonPrimitive p && p.isString() ? p.getAsString() : null;
        if (type == null) return copy;
        if (type.equals("minecraft:slide") || type.equals("slide")) return slide(cells, copy.get("argument"));
        if ((type.equals("minecraft:old_blended_noise") || type.equals("old_blended_noise")) && !copy.has("xz_scale")) {
            copy.addProperty("xz_scale", doubleOf(cells.sampling, "xz_scale", 1.0) / cells.cellWidth);
            copy.addProperty("y_scale", doubleOf(cells.sampling, "y_scale", 1.0) / cells.cellHeight);
            copy.addProperty("xz_factor", doubleOf(cells.sampling, "xz_factor", 80.0));
            copy.addProperty("y_factor", doubleOf(cells.sampling, "y_factor", 160.0));
            // 1.21 limits the smear to 1..8 (8: vanilla overworld); a 1.18.2 file with 16-block cells smeared over 16
            copy.addProperty("smear_scale_multiplier", (double) Math.min(8, cells.cellHeight));
            return copy;
        }
        if (type.equals("minecraft:terrain_shaper_spline") || type.equals("terrain_shaper_spline")) spline[0] = true;
        return copy;
    }

    /** {@code slide(argument)} with the file's slides (1.18.2 {@code NoiseChunk}): towards the target over size cells, offset cells from the top or bottom. */
    private static JsonElement slide(Cells cells, JsonElement argument) {
        JsonElement density = argument == null ? new JsonPrimitive(0.0) : argument;
        int top = cells.minY + cells.height;
        if (cells.top != null && intOf(cells.top, "size", 0) > 0) {
            int size = intOf(cells.top, "size", 0);
            int offset = intOf(cells.top, "offset", 0);
            density = lerp(gradient(top - (size + offset) * cells.cellHeight, top - offset * cells.cellHeight, 1.0, 0.0),
                    doubleOf(cells.top, "target", 0.0), density);
        }
        if (cells.bottom != null && intOf(cells.bottom, "size", 0) > 0) {
            int size = intOf(cells.bottom, "size", 0);
            int offset = intOf(cells.bottom, "offset", 0);
            density = lerp(gradient(cells.minY + offset * cells.cellHeight, cells.minY + (size + offset) * cells.cellHeight, 0.0, 1.0),
                    doubleOf(cells.bottom, "target", 0.0), density);
        }
        return density;
    }

    private static JsonObject gradient(int fromY, int toY, double fromValue, double toValue) {
        JsonObject g = new JsonObject();
        g.addProperty("type", "minecraft:y_clamped_gradient");
        g.addProperty("from_y", fromY);
        g.addProperty("to_y", toY);
        g.addProperty("from_value", fromValue);
        g.addProperty("to_value", toValue);
        return g;
    }

    /** 1.21's {@code DensityFunctions.lerp(delta, min, max)}: {@code delta * (max - min) + min}. */
    private static JsonObject lerp(JsonElement delta, double min, JsonElement max) {
        return binary("minecraft:add", binary("minecraft:mul", delta, binary("minecraft:add", max, new JsonPrimitive(-min))), new JsonPrimitive(min));
    }

    private static JsonObject binary(String type, JsonElement a, JsonElement b) {
        JsonObject o = new JsonObject();
        o.addProperty("type", type);
        o.add("argument1", a);
        o.add("argument2", b);
        return o;
    }

    /** {@code OverworldBiomeBuilder.spawnTarget()}: inland continentalness, any weirdness but the middle band. */
    private static JsonArray overworldSpawnTarget() {
        JsonArray out = new JsonArray();
        out.add(point(-1.0, -0.16));
        out.add(point(0.16, 1.0));
        return out;
    }

    private static JsonObject point(double weirdnessMin, double weirdnessMax) {
        JsonObject p = new JsonObject();
        p.add("temperature", span(-1.0, 1.0));
        p.add("humidity", span(-1.0, 1.0));
        p.add("continentalness", span(-0.11, 1.0));
        p.add("erosion", span(-1.0, 1.0));
        p.addProperty("depth", 0.0);
        p.add("weirdness", span(weirdnessMin, weirdnessMax));
        p.addProperty("offset", 0.0);
        return p;
    }

    private static JsonArray span(double min, double max) {
        JsonArray a = new JsonArray();
        a.add(min);
        a.add(max);
        return a;
    }

    private static int intOf(JsonObject o, String key, int fallback) {
        return o.get(key) instanceof JsonPrimitive p && p.isNumber() ? p.getAsInt() : fallback;
    }

    private static double doubleOf(JsonObject o, String key, double fallback) {
        return o.get(key) instanceof JsonPrimitive p && p.isNumber() ? p.getAsDouble() : fallback;
    }
}
