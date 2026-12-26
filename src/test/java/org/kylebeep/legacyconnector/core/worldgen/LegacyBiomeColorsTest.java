package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.worldgen.LegacyBiomeColors.Kind;

class LegacyBiomeColorsTest {
    private static final ResourceLocation PLAINS = ResourceLocation.withDefaultNamespace("plains"), DESERT = ResourceLocation.withDefaultNamespace("desert");

    @AfterEach
    void clear() {
        LegacyBiomeColors.clear();
    }

    @Test
    void withoutAListenerNothingIsAsked() {
        for (Kind kind : Kind.values()) assertFalse(LegacyBiomeColors.listened(kind));
        assertEquals(0x123456, LegacyBiomeColors.color(Kind.GRASS, PLAINS, 0x123456));
    }

    @Test
    void onlyTheListenedKindAndTheChangedBiomeDiffer() {
        LegacyBiomeColors.Lane lane = (kind, biome, color) -> biome.equals(PLAINS) ? color ^ 0xFF : color;
        LegacyBiomeColors.add(Kind.GRASS, lane);
        LegacyBiomeColors.add(Kind.GRASS, lane);
        assertTrue(LegacyBiomeColors.listened(Kind.GRASS));
        assertFalse(LegacyBiomeColors.listened(Kind.WATER));
        assertEquals(0x1234A9, LegacyBiomeColors.color(Kind.GRASS, PLAINS, 0x123456));
        assertEquals(0x123456, LegacyBiomeColors.color(Kind.GRASS, DESERT, 0x123456));
    }

    @Test
    void theAnswerMayDifferPerCallAndLanesChain() {
        int[] season = {0};
        LegacyBiomeColors.add(Kind.FOLIAGE, (kind, biome, color) -> color + season[0]);
        LegacyBiomeColors.add(Kind.FOLIAGE, (kind, biome, color) -> color * 2);
        assertEquals(20, LegacyBiomeColors.color(Kind.FOLIAGE, PLAINS, 10));
        season[0] = 5;
        assertEquals(30, LegacyBiomeColors.color(Kind.FOLIAGE, PLAINS, 10));
    }

    @Test
    void aFailingLaneKeepsTheColour() {
        LegacyBiomeColors.add(Kind.WATER, (kind, biome, color) -> { throw new IllegalStateException(); });
        assertEquals(7, LegacyBiomeColors.color(Kind.WATER, PLAINS, 7));
    }

    @Test
    void aProbeNotesTheEventWithoutPostingIt() {
        assertFalse(LegacyBiomeColors.probing());
        assertTrue(LegacyBiomeColors.probe(() -> LegacyBiomeColors.probing() ? 1 : 2).posts());
        assertFalse(LegacyBiomeColors.probe(() -> 3).posts());
        assertFalse(LegacyBiomeColors.probing());
    }
}
