package org.kylebeep.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** A 1.17 data pack that replaces a vanilla biome to add a structure, a feature and a mob to it. */
class OldBiomeCopies1171Test {
    private static final String BIOME = """
            {"surface_builder": "minecraft:grass", "depth": -1, "scale": 0.1, "temperature": 0.5, "downfall": 0.5, "precipitation": "rain", "category": "ocean",
             "effects": {"sky_color": 1, "fog_color": 1, "water_color": 1, "water_fog_color": 1},
             "starts": ["minecraft:ship", "minecraft:mineshaft", "coded:tower"],
             "spawners": {"monster": [{"type": "minecraft:zombie", "weight": 95, "minCount": 4, "maxCount": 4},
                                      {"type": "m:pirate", "weight": 5, "minCount": 1, "maxCount": 2}]},
             "spawn_costs": {}, "carvers": {},
             "features": [[], ["minecraft:lake_water"], [], [], [], [], ["minecraft:ore_coal"], [], ["m:weeds", "minecraft:kelp_cold"], ["minecraft:freeze_top_layer"]]}""";

    private static Map<String, byte[]> jar() {
        Map<String, byte[]> m = new LinkedHashMap<>();
        for (String b : new String[] {"minecraft:ocean", "minecraft:deep_warm_ocean", "m:reef"}) {
            put(m, "data/" + b.replace(":", "/worldgen/biome/") + ".json", BIOME);
        }
        put(m, "data/minecraft/worldgen/configured_structure_feature/ship.json",
                "{\"type\": \"minecraft:village\", \"config\": {\"start_pool\": \"minecraft:ships\", \"size\": 1}}");
        put(m, "data/m/worldgen/configured_feature/weeds.json",
                "{\"type\": \"minecraft:decorated\", \"config\": {\"feature\": {\"type\": \"m:weeds\", \"config\": {}}, \"decorator\": {\"type\": \"minecraft:square\", \"config\": {}}}}");
        return m;
    }

    private static void put(Map<String, byte[]> m, String path, String text) {
        m.put(path, text.getBytes(StandardCharsets.UTF_8));
    }

    private static JsonObject read(Map<String, byte[]> m, String path) {
        byte[] b = m.get(path);
        assertTrue(b != null, () -> path + " missing in " + m.keySet());
        return JsonParser.parseString(new String(b, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    /** The stages a 1.17.1 jar's data takes. */
    private static Map<String, byte[]> convert(Map<String, byte[]> jar) {
        DataConverter1201.Stats stats = new DataConverter1201.Stats();
        return DataConverter1201.convertAll(Data1192.convertAll(Data1182.convertAll(jar, stats), java.util.List.of(), stats), stats);
    }

    @Test
    void theStructureNamesItsBiomesAndHasASet() {
        Map<String, byte[]> out = convert(jar());
        JsonObject ship = read(out, "data/minecraft/worldgen/structure/ship.json");
        assertEquals("minecraft:jigsaw", ship.get("type").getAsString());
        assertEquals("#minecraft:has_structure/ship", ship.get("biomes").getAsString());
        assertEquals("beard_thin", ship.get("terrain_adaptation").getAsString());
        assertEquals("[{\"id\":\"minecraft:ocean\",\"required\":false},{\"id\":\"m:reef\",\"required\":false}]",
                read(out, "data/minecraft/tags/worldgen/biome/has_structure/ship.json").get("values").toString());
        JsonObject set = read(out, "data/minecraft/worldgen/structure_set/ship_village_1171.json");
        assertEquals("[{\"structure\":\"minecraft:ship\",\"weight\":1}]", set.get("structures").toString());
        assertEquals(10387312, set.getAsJsonObject("placement").get("salt").getAsInt());
    }

    @Test
    void aStructureRegisteredInCodeGetsTheBiomesToo() {
        assertEquals("[{\"id\":\"minecraft:ocean\",\"required\":false},{\"id\":\"m:reef\",\"required\":false}]",
                read(convert(jar()), "data/coded/tags/worldgen/biome/has_structure/tower.json").get("values").toString());
    }

    @Test
    void vanillasStructuresKeepVanillasBiomes() {
        assertEquals("[{\"id\":\"m:reef\",\"required\":false}]", read(convert(jar()), "data/minecraft/tags/worldgen/biome/has_structure/mineshaft.json").get("values").toString());
    }

    @Test
    void theVanillaBiomeIsReducedToItsAdditions() {
        Map<String, byte[]> out = convert(jar());
        assertFalse(out.keySet().stream().anyMatch(k -> k.startsWith("data/minecraft/worldgen/biome/")), "vanilla's biomes stay vanilla's");
        var modifiers = out.keySet().stream().filter(k -> k.contains("/biome_modifier/")).toList();
        assertEquals(2, modifiers.size(), modifiers.toString());
        boolean features = false;
        boolean spawns = false;
        for (String k : modifiers) {
            assertTrue(k.startsWith("data/legacyconnector/neoforge/biome_modifier/biome/ocean_"), k);
            JsonObject o = read(out, k);
            assertEquals("minecraft:ocean", o.get("biomes").getAsString());
            if (o.get("type").getAsString().equals("neoforge:add_features")) {
                features = true;
                assertEquals("[\"m:weeds\"]", o.get("features").toString());
                assertEquals("vegetal_decoration", o.get("step").getAsString());
            } else {
                spawns = true;
                assertEquals("neoforge:add_spawns", o.get("type").getAsString());
                assertTrue(o.get("spawners").toString().contains("m:pirate") && !o.get("spawners").toString().contains("zombie"), o.toString());
            }
        }
        assertTrue(features && spawns);
        assertTrue(out.containsKey("data/m/worldgen/placed_feature/weeds.json"));
    }

    @Test
    void theModsOwnBiomeIsConverted() {
        JsonObject reef = read(convert(jar()), "data/m/worldgen/biome/reef.json");
        assertTrue(reef.get("has_precipitation").getAsBoolean());
        assertEquals(11, reef.getAsJsonArray("features").size());
    }
}
