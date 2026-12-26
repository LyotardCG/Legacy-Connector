package org.kylebeep.legacyconnector.loader.resource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The fences, walls and panes of 1.8, one vanilla model per set of connections, that mods' models name as parents. */
class ConnectedModelsTest {
    private static JsonObject model(String path) {
        return JsonParser.parseString(new String(VanillaModelShims.json(path), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static String boxes(String path) {
        StringBuilder out = new StringBuilder();
        for (JsonElement e : model(path).getAsJsonArray("elements")) out.append(e.getAsJsonObject().get("from")).append(e.getAsJsonObject().get("to")).append(' ');
        return out.toString().trim();
    }

    @Test
    void aFenceHasAPostAndTwoBarsPerSide() {
        assertEquals("[6,0,6][10,16,10] [7,12,0][9,15,16] [7,12,7][16,15,9] [7,6,0][9,9,16] [7,6,7][16,9,9]", boxes("block/fence_nse"));
        assertEquals("[6,0,6][10,16,10] [7,12,0][9,15,9] [7,6,0][9,9,9]", boxes("block/fence_n"));
        assertEquals("#texture", model("block/fence_nsew").getAsJsonObject("textures").get("particle").getAsString());
    }

    @Test
    void aStraightWallHasAPostOnlyBelowABlock() {
        assertEquals("[5,0,0][11,13,16]", boxes("block/wall_ns"));
        assertEquals("[4,0,4][12,16,12] [5,0,0][11,13,16]", boxes("block/wall_ns_above"));
        JsonObject east = model("block/wall_ne").getAsJsonArray("elements").get(2).getAsJsonObject().getAsJsonObject("faces");
        assertEquals("[5,12,11,16]", east.getAsJsonObject("up").get("uv").toString());
        assertEquals("east", east.getAsJsonObject("east").get("cullface").getAsString());
        assertFalse(east.has("west"), "the face against the post");
    }

    @Test
    void aPaneMeetsItsNeighboursAndNotItself() {
        assertEquals("[7,0,0][9,16,9] [9,0,7][16,16,9]", boxes("block/pane_ne"));
        assertEquals("[7,0,9][9,16,16] [0,0,7][16,16,9]", boxes("block/pane_sew"));
        JsonObject faces = model("block/pane_ne").getAsJsonArray("elements").get(1).getAsJsonObject().getAsJsonObject("faces");
        assertEquals("[7,9,9,16]", faces.getAsJsonObject("up").get("uv").toString());
        assertEquals(90, faces.getAsJsonObject("up").get("rotation").getAsInt());
        assertEquals("[16,0,9,16]", faces.getAsJsonObject("north").get("uv").toString());
        assertEquals("#edge", faces.getAsJsonObject("east").get("texture").getAsString());
    }

    @Test
    void namesThatWereNeverVanillasStayUnknown() {
        assertNull(VanillaModelShims.json("block/fence_inventory"));
        assertNull(VanillaModelShims.json("block/wall_inventory"));
        assertNull(VanillaModelShims.json("block/pane_ns_above"));
        assertNull(VanillaModelShims.json("block/wall_"));
        assertTrue(new String(VanillaModelShims.json("block/hardened_clay_silver"), StandardCharsets.UTF_8).contains("light_gray_terracotta"));
    }
}
