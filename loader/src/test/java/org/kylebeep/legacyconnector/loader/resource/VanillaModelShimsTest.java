package org.kylebeep.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The vanilla models of 1.8.9 to 1.20.1 that 1.21.1 has under no such name (the list is made by tools/compat/vanilla_model_names.py). */
class VanillaModelShimsTest {
    private static List<String> gone() throws Exception {
        try (var in = VanillaModelShimsTest.class.getResourceAsStream("/vanilla-model-names-gone.txt")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        }
    }

    private static JsonObject parse(byte[] json) {
        return JsonParser.parseString(new String(json, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void everyOldNameGivesAModel() throws Exception {
        List<String> missing = new ArrayList<>();
        assertTrue(gone().size() > 1000);
        for (String name : gone()) {
            for (boolean flattened : new boolean[] {false, true}) {
                byte[] json = VanillaModelShims.json(name, flattened);
                if (json == null || !(parse(json).has("parent") || parse(json).has("elements"))) missing.add(name);
            }
        }
        assertEquals(List.of(), missing);
        assertNull(VanillaModelShims.json("block/stone"));
        assertNull(VanillaModelShims.json("block/magma_block"));
    }

    @Test
    void aVariantAndTheParentsOfItsModelAreWritten() {
        Map<String, byte[]> files = new HashMap<>();
        VanillaModelShims.add(Set.of("minecraft:magma", "minecraft:item/record_11", "minecraft:cobblestone_wall_n", "othermod:magma", "stone"), false, files);
        assertEquals(Set.of("assets/minecraft/models/block/magma.json", "assets/minecraft/models/item/record_11.json",
                "assets/minecraft/models/block/cobblestone_wall_n.json", "assets/minecraft/models/block/wall_n.json"), files.keySet());
        assertEquals("minecraft:block/magma", parse(files.get("assets/minecraft/models/block/magma.json")).getAsJsonObject("textures").get("all").getAsString());
        assertEquals("minecraft:item/music_disc_11", parse(files.get("assets/minecraft/models/item/record_11.json")).getAsJsonObject("textures").get("layer0").getAsString());
    }

    @Test
    void grassIsTheGrassBlockBefore113AndThePlantAfter() {
        assertTrue(parse(VanillaModelShims.json("block/grass", false)).get("parent").getAsString().endsWith("grass_block"));
        assertEquals("minecraft:block/short_grass", parse(VanillaModelShims.json("block/grass", true)).getAsJsonObject("textures").get("cross").getAsString());
        Map<String, byte[]> files = new HashMap<>();
        VanillaModelShims.add(Set.of("minecraft:grass", "minecraft:block/grass"), false, files);
        assertEquals(Set.of(), files.keySet());
    }

    @Test
    void anInPlaceModGetsTheModelsItNames() {
        Map<String, byte[]> in = new HashMap<>();
        in.put("assets/m/blockstates/a.json", "{\"variants\":{\"\":{\"model\":\"minecraft:block/grass\"}}}".getBytes(StandardCharsets.UTF_8));
        in.put("assets/m/models/item/b.json", "{\"parent\":\"item/scute\"}".getBytes(StandardCharsets.UTF_8));
        in.put("assets/m/models/item/c.json", "{\"parent\":\"item/generated\",\"textures\":{\"layer0\":\"minecraft:item/scute\"}}".getBytes(StandardCharsets.UTF_8));
        Map<String, byte[]> out = DataConverter1201.convertAll(in, new DataConverter1201.Stats());
        assertTrue(out.containsKey("assets/minecraft/models/block/grass.json"));
        assertEquals("minecraft:item/turtle_scute", parse(out.get("assets/minecraft/models/item/scute.json")).getAsJsonObject("textures").get("layer0").getAsString());
        assertEquals("minecraft:item/turtle_scute", parse(out.get("assets/m/models/item/c.json")).getAsJsonObject("textures").get("layer0").getAsString());
        assertEquals(5, out.size());
    }
}
