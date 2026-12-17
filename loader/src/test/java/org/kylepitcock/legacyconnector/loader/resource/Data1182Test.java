package org.kylepitcock.legacyconnector.loader.resource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Hand-written samples shaped like the world generation files of Forge 1.18.2 jars, converted to 1.19.2's formats. */
class Data1182Test {
    private static Map<String, byte[]> convert(Map<String, String> files, DataConverter1201.Stats stats) {
        Map<String, byte[]> in = new LinkedHashMap<>();
        files.forEach((k, v) -> in.put(k, v.getBytes(StandardCharsets.UTF_8)));
        return Data1182.convertAll(in, stats);
    }

    private static JsonObject json(byte[] data) {
        return JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void aModsConfiguredStructureFeatureIsAStructureKeepingItsConfig() {
        DataConverter1201.Stats stats = new DataConverter1201.Stats();
        Map<String, byte[]> out = convert(Map.of("data/m/worldgen/configured_structure_feature/tower.json", """
                {"type": "m:tower", "config": {"start_pool": "m:tower/start", "size": 5}, "biomes": "#m:has_tower", "adapt_noise": true,
                 "spawn_overrides": {}}"""), stats);
        assertFalse(out.containsKey("data/m/worldgen/configured_structure_feature/tower.json"));
        JsonObject s = json(out.get("data/m/worldgen/structure/tower.json"));
        assertEquals("m:tower", s.get("type").getAsString());
        assertEquals("#m:has_tower", s.get("biomes").getAsString());
        assertEquals("beard_thin", s.get("terrain_adaptation").getAsString());
        assertEquals(5, s.getAsJsonObject("config").get("size").getAsInt());
        assertFalse(s.has("adapt_noise"));
    }

    @Test
    void aVanillaVillageTypeIsAJigsawStructure() {
        DataConverter1201.Stats stats = new DataConverter1201.Stats();
        Map<String, byte[]> out = convert(Map.of("data/m/worldgen/configured_structure_feature/hut_village.json", """
                {"type": "minecraft:village", "config": {"start_pool": "m:village/start", "size": 6}, "biomes": "#m:has_village",
                 "adapt_noise": true, "spawn_overrides": {}}"""), stats);
        JsonObject s = json(out.get("data/m/worldgen/structure/hut_village.json"));
        assertEquals("minecraft:jigsaw", s.get("type").getAsString());
        assertEquals("m:village/start", s.get("start_pool").getAsString());
        assertEquals(6, s.get("size").getAsInt());
        assertEquals("WORLD_SURFACE_WG", s.get("project_start_to_heightmap").getAsString());
        assertTrue(s.get("use_expansion_hack").getAsBoolean());
        assertFalse(s.has("config"));
    }

    @Test
    void anUnconvertibleVanillaTypeIsLeftOutAndTagsMove() {
        DataConverter1201.Stats stats = new DataConverter1201.Stats();
        Map<String, byte[]> out = convert(Map.of(
                "data/m/worldgen/configured_structure_feature/shaft.json", "{\"type\": \"minecraft:mineshaft\", \"config\": {}, \"biomes\": [], \"spawn_overrides\": {}}",
                "data/m/tags/worldgen/configured_structure_feature/towers.json", "{\"values\": [\"m:tower\"]}"), stats);
        assertFalse(out.containsKey("data/m/worldgen/structure/shaft.json"));
        assertTrue(out.containsKey("data/m/tags/worldgen/structure/towers.json"));
        assertEquals(1, stats.counts.get("1182_structure_vanilla_type_left_out"));
    }

    @Test
    void concentricRingsGetPreferredBiomes() {
        Map<String, byte[]> out = convert(Map.of("data/m/worldgen/structure_set/rings.json",
                "{\"structures\": [], \"placement\": {\"type\": \"minecraft:concentric_rings\", \"distance\": 32, \"spread\": 3, \"count\": 128}}"),
                new DataConverter1201.Stats());
        assertTrue(json(out.get("data/m/worldgen/structure_set/rings.json")).getAsJsonObject("placement").has("preferred_biomes"));
    }
    /** A structure tag moves to the 1.19 folder with every entry optional (a structure the mod registered in code may not exist). */
    @Test
    void structureTagsMoveWithOptionalEntries() {
        var stats = new DataConverter1201.Stats();
        var out = convert(Map.of("data/byg/tags/worldgen/configured_structure_feature/arches.json",
                "{\"replace\":false,\"values\":[\"byg:stone_arch\",\"#byg:other\",{\"id\":\"byg:red_rock_arch\",\"required\":true}]}"), stats);
        byte[] tag = out.get("data/byg/tags/worldgen/structure/arches.json");
        var values = JsonParser.parseString(new String(tag, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("values");
        assertEquals(3, values.size());
        for (var v : values) assertFalse(v.getAsJsonObject().get("required").getAsBoolean());
        assertEquals("byg:stone_arch", values.get(0).getAsJsonObject().get("id").getAsString());
        assertEquals("#byg:other", values.get(1).getAsJsonObject().get("id").getAsString());
    }
}
