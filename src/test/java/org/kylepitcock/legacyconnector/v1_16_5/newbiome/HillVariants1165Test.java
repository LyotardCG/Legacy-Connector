package org.kylepitcock.legacyconnector.v1_16_5.newbiome;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.area.Area;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.context.Context;
import org.kylepitcock.legacyconnector.v1_16_5.newbiome.layer.RegionHillsLayer;

/**
 * Loss row 103: the probe of the hills layer. Without a mod's hook the layer keeps a mod biome (vanilla's pairs name only 1.16's own biomes), so it
 * has no variant; the pixel the probe asks for takes the hills path of the layer (a vanilla biome there becomes its hill variant).
 */
class HillVariants1165Test {
    @Test
    void aModBiomeHasNoVariantWithoutAHook() {
        ResourceKey<Biome> mod = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("lc_test", "row103_parent"));
        assertNull(HillVariants1165.of(mod));
        assertNull(HillVariants1165.of(null));
    }

    @Test
    void theProbedPixelTakesTheHillsPath() {
        // 1.16's desert (2) becomes desert hills (17) on the probe's pixel: the one-in-three draw is taken, neither mutation path
        Context first = new Context() {
            @Override
            public int nextRandom(int bound) {
                return 0;
            }

            @Override
            public net.minecraft.world.level.levelgen.synth.ImprovedNoise getBiomeNoise() {
                return null;
            }
        };
        Area desert = (x, z) -> 2;
        Area noise = (x, z) -> 4;
        assertEquals(17, RegionHillsLayer.INSTANCE.applyPixel(first, desert, noise, 0, 0));
    }
}
