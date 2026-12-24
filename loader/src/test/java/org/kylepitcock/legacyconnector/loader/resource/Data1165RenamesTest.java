package org.kylepitcock.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 1.16 data and models through the stage D converter: the grass path's old id and Forge 1.16's composite model parts. */
class Data1165RenamesTest {
    private static JsonObject one(String path, String json) {
        List<DataConverter1201.Out> outs = DataConverter1201.convert(path, json.getBytes(StandardCharsets.UTF_8), new DataConverter1201.Stats());
        assertEquals(1, outs.size());
        return JsonParser.parseString(new String(outs.get(0).data(), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void aTagNamingTheGrassPathNamesTheDirtPath() {
        JsonObject tag = one("data/m/tags/blocks/portal/edge.json",
                "{\"replace\": false, \"values\": [\"minecraft:dirt\", \"minecraft:grass_path\", \"m:soil\"]}");
        assertEquals(JsonParser.parseString("[\"minecraft:dirt\", \"minecraft:dirt_path\", \"m:soil\"]"), tag.get("values"));
    }

    @Test
    void aForge116CompositeModelsPartsAreItsChildren() {
        JsonObject model = one("assets/m/models/item/door.json", "{\"loader\": \"forge:composite\", \"parent\": \"block/block\", \"parts\": {"
                + "\"main\": {\"parent\": \"m:block/door\"}, \"overlay\": {\"parent\": \"m:block/door_overlay\"}}}");
        assertEquals("neoforge:composite", model.get("loader").getAsString());
        assertFalse(model.has("parts"));
        assertEquals(JsonParser.parseString("{\"main\": {\"parent\": \"m:block/door\"}, \"overlay\": {\"parent\": \"m:block/door_overlay\"}}"),
                model.get("children"));
    }

    @Test
    void aDoorModelNamesThePerHingeTemplate() {
        assertEquals("minecraft:block/door_bottom_right",
                one("assets/m/models/block/oak_door_bottom_hinge.json", "{\"parent\": \"block/door_bottom_rh\", \"textures\": {\"bottom\": \"m:block/b\"}}")
                        .get("parent").getAsString());
        assertEquals("minecraft:block/door_top_left",
                one("assets/m/models/block/oak_door_top.json", "{\"parent\": \"minecraft:block/door_top\"}").get("parent").getAsString());
    }
}
