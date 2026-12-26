package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.TreeSet;
import org.junit.jupiter.api.Test;

class VanillaClimates1122Test {
    @Test
    void everyVanillaBiomeHasItsClimate() {
        var fields = new TreeSet<String>();
        for (var f : legacyconnector.v1_12_2.net.minecraft.init.Biomes.class.getDeclaredFields()) {
            if (f.getType() == legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.class) fields.add(f.getName());
        }
        fields.remove("DEFAULT"); // ocean again
        assertEquals(fields, new TreeSet<>(VanillaClimates1122.fields()));
        assertEquals(2.0F, VanillaClimates1122.of("DESERT").temperature());
        assertFalse(VanillaClimates1122.of("DESERT").rain());
        assertTrue(VanillaClimates1122.of("ICE_PLAINS").snow());
    }
}
