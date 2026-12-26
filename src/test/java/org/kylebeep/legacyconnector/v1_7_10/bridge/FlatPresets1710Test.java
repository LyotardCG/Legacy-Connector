package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.gen.FlatLayerInfo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod's superflat preset as a modern one. That the game lists it needs a client. */
class FlatPresets1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static JsonObject read(Map<String, Supplier<byte[]>> files, String path) {
        assertTrue(files.containsKey(path), () -> path + " of " + files.keySet());
        return JsonParser.parseString(new String(files.get(path).get(), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void layersAreTurnedOverAndNothingIsGeneratedUnlessNamed() {
        FlatPresets1710.add("Sky Isles", Items.stick, BiomeGenBase.desert, null, List.of(new FlatLayerInfo(1, Blocks.grass), new FlatLayerInfo(3, Blocks.stone)));
        Map<String, Supplier<byte[]>> files = new HashMap<>();
        FlatPresets1710.contribute(files);
        JsonObject preset = read(files, "data/legacyconnector/worldgen/flat_level_generator_preset/sky_isles.json");
        assertEquals("minecraft:stick", preset.get("display").getAsString());
        JsonObject settings = preset.getAsJsonObject("settings");
        assertEquals("minecraft:desert", settings.get("biome").getAsString());
        JsonArray layers = settings.getAsJsonArray("layers");
        assertEquals("minecraft:stone", layers.get(0).getAsJsonObject().get("block").getAsString());
        assertEquals(3, layers.get(0).getAsJsonObject().get("height").getAsInt());
        assertEquals("minecraft:grass_block", layers.get(1).getAsJsonObject().get("block").getAsString());
        assertFalse(settings.get("features").getAsBoolean());
        assertEquals(0, settings.getAsJsonArray("structure_overrides").size());
        JsonObject tag = read(files, "data/minecraft/tags/worldgen/flat_level_generator_preset/visible.json");
        assertTrue(tag.getAsJsonArray("values").toString().contains("legacyconnector:sky_isles"));
    }

    @Test
    void featureNamesBecomeStructuresAndFlags() {
        JsonObject s = FlatPresets1710.settings("minecraft:plains", new JsonArray(), List.of("village", "decoration", "lava_lake", "unknown"));
        assertEquals("[\"minecraft:villages\"]", s.getAsJsonArray("structure_overrides").toString());
        assertTrue(s.get("features").getAsBoolean());
        assertTrue(s.get("lakes").getAsBoolean());
    }

    @Test
    void waterLakesAndDungeonsAloneSwitchNothingElseOn() {
        JsonObject s = FlatPresets1710.settings("minecraft:plains", new JsonArray(), List.of("lake", "dungeon"));
        assertFalse(s.get("features").getAsBoolean());
        assertFalse(s.get("lakes").getAsBoolean());
    }

    @Test
    void theLayersEndAt256AsTheOldGameReadThem() {
        FlatPresets1710.add("Too High", Items.stick, BiomeGenBase.plains, null, List.of(new FlatLayerInfo(9, Blocks.grass), new FlatLayerInfo(5000, Blocks.dirt), new FlatLayerInfo(6, Blocks.stone)));
        Map<String, Supplier<byte[]>> files = new HashMap<>();
        FlatPresets1710.contribute(files);
        JsonArray layers = read(files, "data/legacyconnector/worldgen/flat_level_generator_preset/too_high.json").getAsJsonObject("settings").getAsJsonArray("layers");
        assertEquals(6, layers.get(0).getAsJsonObject().get("height").getAsInt());
        assertEquals(250, layers.get(1).getAsJsonObject().get("height").getAsInt());
        assertEquals(0, layers.get(2).getAsJsonObject().get("height").getAsInt());
    }
}
