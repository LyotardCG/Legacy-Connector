package org.kylepitcock.legacyconnector.v1_16_5.newbiome;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.layer.Layer;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.layer.Layers;

/**
 * 1.16's overworld layer stack ({@code Layers.getDefaultLayer}) gives the biome numbers 1.16.5 gave: the expected hashes were taken from 1.16.5's own
 * {@code LayerUtil} (same seed, settings and sample grid). Forge 36's unmodded biome lists pick as vanilla's arrays did, so they match without mods.
 */
class DefaultLayer1165Test {
    private static long sample(Layer layer) {
        long h = 1125899906842597L;
        for (int x = -96; x < 96; x += 3) {
            for (int z = -96; z < 96; z += 3) h = 31 * h + layer.area.get(x * 7, z * 7);
        }
        return h;
    }

    @Test
    void theStackGivesTheBiomes1165Gave() {
        assertEquals(3581102445610110543L, sample(Layers.getDefaultLayer(12345L, false, 4, 4)));
        assertEquals(-5647728628434636536L, sample(Layers.getDefaultLayer(-987654321L, true, 6, 4)));
        assertEquals(4835624637008744788L, sample(Layers.getDefaultLayer(42L, false, 1, 1)));
    }

    @Test
    void theFirstPixelsMatch() {
        Layer layer = Layers.getDefaultLayer(12345L, false, 4, 4);
        int[] expected = {4, 18, 4, 4, 16, 0, 0, 1, 1, 4, 4, 45, 48, 45, 45, 48, 48, 45, 45, 45, 24, 0, 0, 1, 0, 0, 24, 3, 5, 5};
        for (int i = 0; i < expected.length; i++) {
            int z = -96 + 3 * i;
            assertEquals(expected[i], layer.area.get(-96 * 7, z * 7), "pixel " + i);
        }
    }
}
