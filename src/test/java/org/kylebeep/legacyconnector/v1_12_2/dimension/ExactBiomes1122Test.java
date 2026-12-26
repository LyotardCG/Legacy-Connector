package org.kylebeep.legacyconnector.v1_12_2.dimension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeProvider;
import net.minecraft.core.HolderSet;
import org.junit.jupiter.api.Test;

/**
 * The biome of a block column in a 1.12.2 dimension is the provider's own, not the one of its 4x4 cell: a structure that asks for its biome 45 blocks
 * to each side found fewer places than in the original, shuffled a shorter list and stood somewhere else (The Betweenlands' Sludge Worm Dungeon, #316).
 */
class ExactBiomes1122Test {
    /** Desert west of x=5, plains from there on: the border runs through a cell. */
    static class Border extends BiomeProvider {
        int asked;

        @Override
        public Biome getBiome(BlockPos pos) {
            asked++;
            if (pos.getX() > 1000) throw new IllegalStateException("too far");
            return pos.getX() < 5 ? Biomes.DESERT : Biomes.PLAINS;
        }
    }

    private static LegacyBiomeSource1122 source(BiomeProvider provider) throws Exception {
        var source = new LegacyBiomeSource1122(20, HolderSet.direct());
        var field = LegacyBiomeSource1122.class.getDeclaredField("provider");
        field.setAccessible(true);
        field.set(source, provider);
        return source;
    }

    @Test
    void everyColumnOfACellHasItsOwnBiome() throws Exception {
        var provider = new Border();
        var source = source(provider);
        assertSame(Biomes.DESERT, source.exactLegacy(4, -3));
        assertSame(Biomes.PLAINS, source.exactLegacy(5, -3));
        assertSame(Biomes.DESERT, source.exactLegacy(-17, -3));
        assertSame(Biomes.DESERT, source.exactLegacy(4, -3));
        assertEquals(3, provider.asked, "a column is asked once");
    }

    @Test
    void aProviderThatCannotAnswerLeavesItToTheModernSource() throws Exception {
        assertNull(source(new Border()).exactLegacy(2000, 0));
    }
}
