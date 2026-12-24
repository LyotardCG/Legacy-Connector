package org.kylepitcock.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** ATM7 run s2: 1.18.2 noise settings (a router, slides and sampling in "noise", no spawn target) were left out of the registry. */
class NoiseSettings1182Test {
    private static JsonObject settings(String router) {
        return JsonParser.parseString("""
                {"sea_level": 0, "noise": {"min_y": -64, "height": 384, "size_horizontal": 1, "size_vertical": 2,
                  "sampling": {"xz_scale": 1, "y_scale": 1, "xz_factor": 80, "y_factor": 160},
                  "top_slide": {"target": -0.078125, "size": 2, "offset": 8},
                  "bottom_slide": {"target": 0.1171875, "size": 3, "offset": 0},
                  "terrain_shaper": {"offset": 0, "factor": 0, "jaggedness": 0}},
                 "noise_router": {"final_density": %s}}
                """.formatted(router)).getAsJsonObject();
    }

    @Test
    void aRouterWithoutSpawnTargetIs1182AndGetsTheOverworldOne() {
        JsonObject o = settings("0");
        assertTrue(NoiseSettings1182.is1182(o));
        assertFalse(NoiseSettings1182.convert(o));
        assertEquals(2, o.getAsJsonArray("spawn_target").size());
        assertEquals(-0.11, o.getAsJsonArray("spawn_target").get(0).getAsJsonObject().getAsJsonArray("continentalness").get(0).getAsDouble());
        assertFalse(o.getAsJsonObject("noise").has("sampling"));
        assertFalse(o.getAsJsonObject("noise").has("top_slide"));
        assertFalse(NoiseSettings1182.is1182(o), "once");
    }

    @Test
    void oldBlendedNoiseTakesTheSamplingPerCell() {
        JsonObject o = settings("{\"type\": \"minecraft:old_blended_noise\"}");
        NoiseSettings1182.convert(o);
        JsonObject noise = o.getAsJsonObject("noise_router").getAsJsonObject("final_density");
        // vanilla 1.18.2's overworld sampling is 1.21.1's overworld base noise
        assertEquals(0.25, noise.get("xz_scale").getAsDouble());
        assertEquals(0.125, noise.get("y_scale").getAsDouble());
        assertEquals(80.0, noise.get("xz_factor").getAsDouble());
        assertEquals(160.0, noise.get("y_factor").getAsDouble());
        assertEquals(8.0, noise.get("smear_scale_multiplier").getAsDouble());
    }

    @Test
    void aSlideBecomesLerpsOnTheFilesSlides() {
        JsonObject o = settings("{\"type\": \"minecraft:slide\", \"argument\": 0.5}");
        NoiseSettings1182.convert(o);
        // bottom (applied last): add(mul(gradient, add(inner, -target)), target)
        JsonObject bottom = o.getAsJsonObject("noise_router").getAsJsonObject("final_density");
        assertEquals("minecraft:add", bottom.get("type").getAsString());
        assertEquals(0.1171875, bottom.get("argument2").getAsDouble());
        JsonObject g = bottom.getAsJsonObject("argument1").getAsJsonObject("argument1");
        assertEquals("minecraft:y_clamped_gradient", g.get("type").getAsString());
        assertEquals(-64, g.get("from_y").getAsInt());
        assertEquals(-64 + 3 * 8, g.get("to_y").getAsInt());
        // top: from 320 - (2 + 8) * 8 (value 1) to 320 - 8 * 8 (value 0), the overworld's 1.21 slide
        JsonObject top = bottom.getAsJsonObject("argument1").getAsJsonObject("argument2").getAsJsonObject("argument1");
        assertEquals(-0.078125, top.get("argument2").getAsDouble());
        JsonObject tg = top.getAsJsonObject("argument1").getAsJsonObject("argument1");
        assertEquals(240, tg.get("from_y").getAsInt());
        assertEquals(256, tg.get("to_y").getAsInt());
        assertEquals(1.0, tg.get("from_value").getAsDouble());
        assertEquals(0.5, top.getAsJsonObject("argument1").getAsJsonObject("argument2").get("argument1").getAsDouble(), "the slid input");
    }

    @Test
    void aTerrainShaperSplineIsCounted() {
        JsonObject o = settings("{\"type\": \"minecraft:terrain_shaper_spline\", \"spline\": \"offset\"}");
        assertTrue(NoiseSettings1182.convert(o));
    }
}
