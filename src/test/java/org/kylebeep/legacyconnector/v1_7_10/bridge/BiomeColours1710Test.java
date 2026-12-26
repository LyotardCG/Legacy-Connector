package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenForest;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenMesa;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenMutated;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenSwamp;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import testmod1710.Biomes1710;

/** A 1.7.10 biome's grass and leaves have the colour of its climate, or of its class. No colour map is loaded here, as on a dedicated server. */
class BiomeColours1710Test {
    private BiomeGenBase[] before;

    @BeforeAll
    static void boot() throws Exception {
        EnchantmentRules1710Test.bootstrap();
    }

    @BeforeEach
    void keep() {
        before = BiomeGenBase.getBiomeGenArray().clone();
    }

    @AfterEach
    void restore() {
        System.arraycopy(before, 0, BiomeGenBase.getBiomeGenArray(), 0, before.length);
        legacyconnector.v1_7_10.net.minecraft.world.ColorizerGrass.setGrassBiomeColorizer(null);
        legacyconnector.v1_7_10.net.minecraft.world.ColorizerFoliage.setFoliageBiomeColorizer(null);
    }

    private static JsonObject colours(BiomeGenBase biome) {
        var effects = new JsonObject();
        effects.addProperty("grass_color_modifier", "swamp"); // the template's
        effects.addProperty("foliage_color", 1);
        LegacyBiomes.colours(effects, biome);
        return effects;
    }

    /** A colour map whose every colour is its own number, so a colour says which place of the map was read. */
    private static int[] numbered() {
        return java.util.stream.IntStream.range(0, 65536).toArray();
    }

    private static int place(int x, int y) {
        return y << 8 | x;
    }

    @Test
    void theClimatesColour() {
        legacyconnector.v1_7_10.net.minecraft.world.ColorizerGrass.setGrassBiomeColorizer(numbered());
        legacyconnector.v1_7_10.net.minecraft.world.ColorizerFoliage.setFoliageBiomeColorizer(numbered());
        var plain = new Biomes1710.Plain(200);
        plain.setTemperatureRainfall(0.8F, 0.4F);
        assertEquals(place(50, 173), plain.getBiomeGrassColor(0, 64, 0));
        assertEquals(place(50, 173), plain.getBiomeFoliageColor(0, 64, 0));
        plain.setTemperatureRainfall(2.0F, 0.0F);
        assertEquals(place(0, 255), plain.getBiomeGrassColor(0, 64, 0), "hot and dry");
        assertEquals(place(0, 255), plain.getBiomeFoliageColor(0, 64, 0));
        assertEquals(new JsonObject(), colours(plain), "the client's own map gives it");
    }

    @Test
    void itIsColderUpThere() {
        var plain = new Biomes1710.Plain(200);
        plain.setTemperatureRainfall(0.8F, 0.4F);
        assertEquals(0.8F, plain.getFloatTemperature(5, 64, 9));
        float high = plain.getFloatTemperature(5, 164, 9);
        assertEquals(0.8F - 100 * 0.05F / 30.0F, high, 4.0F * 0.05F / 30.0F + 1.0E-6F, "the noise moves it by four blocks at most");
        assertNotEquals(high, plain.getFloatTemperature(500, 164, 9), "not the same everywhere");
        assertNotEquals(plain.getBiomeGrassColor(5, 64, 9), plain.getBiomeGrassColor(5, 164, 9));
    }

    @Test
    void swampsForestsAndMesas() {
        var swamp = new BiomeGenSwamp(200);
        var seen = new java.util.TreeSet<Integer>();
        for (int x = 0; x < 2000; x += 40) seen.add(swamp.getBiomeGrassColor(x, 64, 0));
        assertEquals(java.util.Set.of(5011004, 6975545), seen);
        assertEquals(6975545, swamp.getBiomeFoliageColor(0, 64, 0));
        assertEquals("swamp", colours(swamp).get("grass_color_modifier").getAsString());
        assertEquals(6975545, colours(swamp).get("foliage_color").getAsInt());
        assertFalse(colours(swamp).has("grass_color"));

        var roofed = new BiomeGenForest(201, 3);
        int map = roofed.mcc$mapGrass(0, 64, 0);
        assertEquals((map & 16711422) + 2634762 >> 1, roofed.getBiomeGrassColor(0, 64, 0));
        assertEquals(map, new BiomeGenForest(202, 0).getBiomeGrassColor(0, 64, 0));
        assertEquals("{\"grass_color_modifier\":\"dark_forest\"}", colours(roofed).toString());

        var mesa = new BiomeGenMesa(203, false, false);
        assertEquals(9470285, colours(mesa).get("grass_color").getAsInt());
        assertEquals(10387789, colours(mesa).get("foliage_color").getAsInt());
        assertEquals("swamp", colours(new BiomeGenMutated(204, swamp)).get("grass_color_modifier").getAsString(), "a mutated biome has its base's");
    }

    @Test
    void theGamesOwn() {
        legacyconnector.v1_7_10.net.minecraft.world.ColorizerGrass.setGrassBiomeColorizer(numbered());
        assertEquals(6975545, BiomeGenBase.swampland.getBiomeFoliageColor(0, 64, 0));
        assertEquals(9470285, BiomeGenBase.mesaPlateau.getBiomeGrassColor(0, 64, 0));
        assertEquals(new BiomeGenForest(201, 3).getBiomeGrassColor(0, 64, 0), BiomeGenBase.roofedForest.getBiomeGrassColor(0, 64, 0));
        assertEquals(place(50, 173), BiomeGenBase.plains.getBiomeGrassColor(0, 64, 0));
    }

    /** A mod's own colour goes before the class's, and the game's modifier would paint over it. */
    @Test
    void aModsOwnColour() {
        var own = colours(new Biomes1710.PinkSwamp(200));
        assertFalse(own.has("grass_color_modifier"));
        assertEquals(0xFF00FF, own.get("grass_color").getAsInt());
        assertEquals(6975545, own.get("foliage_color").getAsInt());
    }
}
