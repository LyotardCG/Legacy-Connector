package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Forge 1.7.10's ore recipes in the generated pack: vanilla ingredients take the legacy items registered under their ore name. */
class VanillaOreRecipes1710Test {
    private static final Map<String, List<JsonElement>> EXTRA = Map.of(
            "minecraft:red_dye", List.of(JsonParser.parseString("{\"item\":\"legacy:red_dye\"}")),
            "minecraft:stick", List.of(JsonParser.parseString("{\"item\":\"legacy:stick\"}")));

    private static JsonObject json(String s) {
        return JsonParser.parseString(s).getAsJsonObject();
    }

    @Test
    void forgesListMapsEveryDyeAndTheOldDyeItems() {
        assertEquals("dyeRed", VanillaOreRecipes1710.ORE_OF.get("minecraft:red_dye"));
        assertEquals("dyeLightGray", VanillaOreRecipes1710.ORE_OF.get("minecraft:light_gray_dye"));
        assertEquals("dyeBlue", VanillaOreRecipes1710.ORE_OF.get("minecraft:lapis_lazuli"));
        assertEquals("dyeWhite", VanillaOreRecipes1710.ORE_OF.get("minecraft:bone_meal"));
        assertEquals("paneGlassMagenta", VanillaOreRecipes1710.ORE_OF.get("minecraft:magenta_stained_glass_pane"));
        assertEquals("stickWood", VanillaOreRecipes1710.ORE_OF.get("minecraft:stick"));
    }

    @Test
    void aShapelessDyeIngredientTakesTheLegacyDye() {
        JsonObject r = json("{\"type\":\"minecraft:crafting_shapeless\",\"ingredients\":[{\"item\":\"minecraft:red_dye\"},"
                + "{\"item\":\"minecraft:white_wool\"}],\"result\":{\"id\":\"minecraft:red_wool\",\"count\":1}}");
        assertTrue(VanillaOreRecipes1710.rewrite(r, EXTRA));
        assertEquals("[{\"item\":\"minecraft:red_dye\"},{\"item\":\"legacy:red_dye\"}]", r.getAsJsonArray("ingredients").get(0).toString());
        assertEquals("{\"item\":\"minecraft:white_wool\"}", r.getAsJsonArray("ingredients").get(1).toString());
    }

    @Test
    void aShapedKeyTakesTheLegacyStick() {
        JsonObject r = json("{\"type\":\"minecraft:crafting_shaped\",\"key\":{\"#\":{\"item\":\"minecraft:stick\"},\"X\":{\"tag\":\"minecraft:planks\"}},"
                + "\"pattern\":[\"X\",\"#\",\"#\"],\"result\":{\"id\":\"minecraft:wooden_shovel\"}}");
        assertTrue(VanillaOreRecipes1710.rewrite(r, EXTRA));
        assertEquals("[{\"item\":\"minecraft:stick\"},{\"item\":\"legacy:stick\"}]", r.getAsJsonObject("key").get("#").toString());
        assertEquals("{\"tag\":\"minecraft:planks\"}", r.getAsJsonObject("key").get("X").toString());
    }

    @Test
    void forgesExclusionsAndDisabledRecipesStayAsTheyAre() {
        JsonObject stairs = json("{\"type\":\"minecraft:crafting_shaped\",\"key\":{\"#\":{\"item\":\"minecraft:stick\"}},\"pattern\":[\"#\"],"
                + "\"result\":{\"id\":\"minecraft:oak_stairs\"}}");
        assertFalse(VanillaOreRecipes1710.rewrite(stairs, EXTRA));
        JsonObject disabled = json("{\"neoforge:conditions\":[{\"type\":\"neoforge:false\"}],\"type\":\"minecraft:crafting_shapeless\","
                + "\"ingredients\":[{\"item\":\"minecraft:red_dye\"}],\"result\":{\"id\":\"minecraft:red_wool\"}}");
        assertFalse(VanillaOreRecipes1710.rewrite(disabled, EXTRA));
        JsonObject smelting = json("{\"type\":\"minecraft:smelting\",\"ingredient\":{\"item\":\"minecraft:stick\"},\"result\":{\"id\":\"minecraft:charcoal\"}}");
        assertFalse(VanillaOreRecipes1710.rewrite(smelting, EXTRA));
    }

    @Test
    void anIngredientWithoutALegacyItemIsUntouched() {
        JsonObject r = json("{\"type\":\"minecraft:crafting_shapeless\",\"ingredients\":[{\"item\":\"minecraft:blue_dye\"}],"
                + "\"result\":{\"id\":\"minecraft:blue_wool\"}}");
        assertFalse(VanillaOreRecipes1710.rewrite(r, EXTRA));
    }
}
