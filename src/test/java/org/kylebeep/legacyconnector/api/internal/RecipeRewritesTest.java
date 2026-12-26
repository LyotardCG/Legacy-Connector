package org.kylebeep.legacyconnector.api.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.api.LegacyApi;
import org.kylebeep.legacyconnector.core.recipe.SameThings;

/** API 0.5 {@code LegacyRecipes}: the JSON rewrites of translated legacy recipes (no game). */
class RecipeRewritesTest {
    private static JsonObject json(String s) {
        return JsonParser.parseString(s).getAsJsonObject();
    }

    @Test
    void apiVersionIs05() {
        assertEquals("0.5", LegacyApi.API_VERSION);
    }

    @Test
    void groupedItemIngredientsTakeTheTag() {
        JsonObject r = json("""
                {"type":"minecraft:crafting_shaped","key":{"A":{"item":"a:sapling"},"B":{"item":"minecraft:stick"},
                 "C":[{"item":"b:sapling"},{"item":"minecraft:dirt"}]},"result":{"id":"a:sapling","count":1}}""");
        assertTrue(SameThings.widen(r, Map.of("a:sapling", "x:same/sapling", "b:sapling", "x:same/sapling")));
        JsonObject key = r.getAsJsonObject("key");
        assertEquals("x:same/sapling", key.getAsJsonObject("A").get("tag").getAsString());
        assertEquals("minecraft:stick", key.getAsJsonObject("B").get("item").getAsString());
        assertEquals("x:same/sapling", key.getAsJsonArray("C").get(0).getAsJsonObject().get("tag").getAsString());
        assertEquals("a:sapling", r.getAsJsonObject("result").get("id").getAsString(), "the result is never widened");
    }

    @Test
    void ingredientsWithComponentsStay() {
        JsonObject r = json("""
                {"type":"minecraft:smelting","ingredient":{"type":"neoforge:components","items":"a:sapling","components":{}},"result":{"id":"a:log"}}""");
        assertFalse(SameThings.widen(r, Map.of("a:sapling", "x:same/sapling")));
    }

    @Test
    void resultSwapDropsComponentsAndKeepsCount() {
        JsonObject r = json("""
                {"type":"minecraft:crafting_shapeless","ingredients":[{"item":"minecraft:stick"}],
                 "result":{"id":"old:drain","count":3,"components":{"minecraft:damage":2}}}""");
        assertTrue(RecipeRewrites.swapResult(r, Map.of("old:drain", "new:drain")));
        JsonObject result = r.getAsJsonObject("result");
        assertEquals("new:drain", result.get("id").getAsString());
        assertEquals(3, result.get("count").getAsInt());
        assertFalse(result.has("components"));
        assertFalse(RecipeRewrites.swapResult(r, Map.of("old:drain", "new:drain")), "already swapped");
    }
}
