package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeForest;
import legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeSwamp;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Biomes1122;

/** A 1.12.2 biome's grass and leaves where no colour map is loaded, as on a dedicated server: every one was black. */
class BiomeColours1122Test {
    private static final BlockPos AT = new BlockPos(0, 64, 0);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static JsonObject colours(Biome biome) {
        var effects = new JsonObject();
        LegacyBiomes1122.colours(effects, biome);
        return effects;
    }

    /** A colour map whose every colour is its own number, so a colour says which place of the map was read. */
    private static int[] numbered() {
        return java.util.stream.IntStream.range(0, 65536).toArray();
    }

    private static int place(int x, int y) {
        return y << 8 | x;
    }

    @BeforeEach
    void aMap() {
        legacyconnector.v1_12_2.net.minecraft.world.ColorizerGrass.setGrassBiomeColorizer(numbered());
        legacyconnector.v1_12_2.net.minecraft.world.ColorizerFoliage.setFoliageBiomeColorizer(numbered());
    }

    /** The game's own maps, which no test loads. */
    @AfterEach
    void noMap() {
        legacyconnector.v1_12_2.net.minecraft.world.ColorizerGrass.setGrassBiomeColorizer(new int[65536]);
        legacyconnector.v1_12_2.net.minecraft.world.ColorizerFoliage.setFoliageBiomeColorizer(new int[65536]);
    }

    @Test
    void theClimatesColour() {
        var plain = new Biomes1122.Plain(0.8F, 0.4F);
        assertEquals(place(50, 173), plain.getGrassColorAtPos(AT) & 0xFFFFFF);
        assertEquals(place(50, 173), plain.getFoliageColorAtPos(AT) & 0xFFFFFF);
        assertEquals(new JsonObject(), colours(plain), "the client's own map gives it");
        assertEquals(new JsonObject(), colours(new Biomes1122.Plain(2.0F, 0.0F)));
    }

    @Test
    void swampsAndForests() {
        var swamp = new BiomeSwamp(new Biome.BiomeProperties("Swamp"));
        assertEquals("swamp", colours(swamp).get("grass_color_modifier").getAsString());
        assertEquals(6975545, colours(swamp).get("foliage_color").getAsInt());
        var roofed = new BiomeForest(BiomeForest.Type.ROOFED, new Biome.BiomeProperties("Roofed").setTemperature(0.8F).setRainfall(0.4F));
        assertEquals((place(50, 173) & 16711422) + 2634762 >> 1, roofed.getGrassColorAtPos(AT) & 0xFFFFFF);
        assertEquals("{\"grass_color_modifier\":\"dark_forest\"}", colours(roofed).toString());
        var own = colours(new Biomes1122.PinkSwamp());
        assertFalse(own.has("grass_color_modifier"));
        assertEquals(0xFF00FF, own.get("grass_color").getAsInt());
    }

    @Test
    void theGamesOwn() {
        assertEquals(6975545, Biomes.SWAMPLAND.getFoliageColorAtPos(AT));
        assertEquals(9470285, Biomes.MESA_ROCK.getGrassColorAtPos(AT));
        assertEquals(10387789, Biomes.MESA.getFoliageColorAtPos(AT));
    }
}
