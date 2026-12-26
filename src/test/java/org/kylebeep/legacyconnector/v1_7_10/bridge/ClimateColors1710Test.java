package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.google.gson.JsonObject;
import legacyconnector.v1_7_10.net.minecraft.world.ColorizerFoliage;
import legacyconnector.v1_7_10.net.minecraft.world.ColorizerGrass;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The grass and leaf colours of a 1.7.10 biome (BiomeGenBase, BiomeGenSwamp, BiomeGenMesa, BiomeGenForest, BiomeGenMutated: their bytecode). */
class ClimateColors1710Test {
    @BeforeAll
    static void boot() throws Exception {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void theClimateGivesTheColour() {
        assertNotEquals(BiomeGenBase.jungle.getBiomeGrassColor(0, 64, 0), BiomeGenBase.icePlains.getBiomeGrassColor(0, 64, 0));
        assertEquals(ColorizerGrass.getGrassColor(0.95F, 0.9F), BiomeGenBase.jungle.getBiomeGrassColor(0, 64, 0));
        assertEquals(ColorizerFoliage.getFoliageColor(0.95F, 0.9F), BiomeGenBase.jungle.getBiomeFoliageColor(0, 64, 0));
    }

    @Test
    void theBiomesWithColoursOfTheirOwnKeepThem() {
        assertEquals(6975545, BiomeGenBase.swampland.getBiomeFoliageColor(9, 64, 9));
        assertEquals(9470285, BiomeGenBase.mesa.getBiomeGrassColor(9, 64, 9));
        assertEquals(10387789, BiomeGenBase.mesaPlateau_F.getBiomeFoliageColor(9, 64, 9));
        int climate = ColorizerGrass.getGrassColor(0.7F, 0.8F);
        assertEquals((climate & 16711422) + 2634762 >> 1, BiomeGenBase.roofedForest.getBiomeGrassColor(9, 64, 9));
    }

    /** The colour maps are not loaded when a mod's biome is written, so a climate's colour must not be fixed in it. */
    @Test
    void onlyAColourOfItsOwnIsWrittenIntoABiome() throws Exception {
        JsonObject plain = effects(new BiomeGenBase(231, false) {}.setTemperatureRainfall(0.95F, 0.9F));
        assertFalse(plain.has("grass_color") || plain.has("foliage_color"), plain::toString);
        JsonObject own = effects(new BiomeGenBase(232, false) {
            @Override
            public int getBiomeGrassColor(int x, int y, int z) {
                return 0x123456;
            }
        });
        assertEquals(0x123456, own.get("grass_color").getAsInt());
        assertFalse(own.has("foliage_color"));
    }

    private static JsonObject effects(BiomeGenBase biome) throws Exception {
        var json = LegacyBiomes.class.getDeclaredMethod("biomeJson", BiomeGenBase.class);
        json.setAccessible(true);
        return ((JsonObject) json.invoke(null, biome)).getAsJsonObject("effects");
    }
}
