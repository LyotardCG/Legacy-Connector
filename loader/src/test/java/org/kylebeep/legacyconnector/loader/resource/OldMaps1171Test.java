package org.kylebeep.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Explorer maps of 1.13 to 1.17 loot name a structure: the layer's own function reads them, the rest of the table goes on as before. */
class OldMaps1171Test {
    private static final String TABLE = """
            {"type":"minecraft:chest","pools":[{"rolls":1,"entries":[{"type":"minecraft:alternatives","children":[{"type":"minecraft:item","name":"minecraft:map",
            "functions":[{"function":"minecraft:exploration_map","destination":"a_mod:tower","decoration":"red_x","zoom":1,"skip_existing_chunks":false}]}]}]}]}""";

    private static JsonObject function(Map<String, byte[]> files, String path) {
        return JsonParser.parseString(new String(files.get(path), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("pools").get(0).getAsJsonObject()
                .getAsJsonArray("entries").get(0).getAsJsonObject().getAsJsonArray("children").get(0).getAsJsonObject().getAsJsonArray("functions").get(0).getAsJsonObject();
    }

    @Test
    void theFunctionIsTheLayersAndKeepsItsFieldsThroughTheOtherConversions() {
        Map<String, byte[]> in = Map.of("data/a_mod/loot_tables/chests/map.json", TABLE.getBytes(StandardCharsets.UTF_8));
        DataConverter1201.Stats stats = new DataConverter1201.Stats();
        Map<String, byte[]> out = DataConverter1201.convertAll(OldMaps1171.convertAll(in, true, stats), stats);
        JsonObject map = function(out, "data/a_mod/loot_table/chests/map.json");
        assertEquals("legacyconnector:exploration_map_1171", map.get("function").getAsString());
        assertEquals("a_mod:tower", map.get("destination").getAsString());
        assertEquals("red_x", map.get("decoration").getAsString());
        assertEquals(1, map.get("zoom").getAsInt());
        assertFalse(map.get("skip_existing_chunks").getAsBoolean());
        assertTrue(map.get("feature_names").getAsBoolean());
        assertFalse(function(DataConverter1201.convertAll(OldMaps1171.convertAll(in, false, stats), stats), "data/a_mod/loot_table/chests/map.json").has("feature_names"));
    }

    @Test
    void otherFilesAreLeftAlone() {
        Map<String, byte[]> in = Map.of("data/a_mod/recipes/map.json", TABLE.getBytes(StandardCharsets.UTF_8), "data/a_mod/loot_tables/a.json", "{}".getBytes(StandardCharsets.UTF_8));
        assertSame(in, OldMaps1171.convertAll(in, false, new DataConverter1201.Stats()));
    }
}
