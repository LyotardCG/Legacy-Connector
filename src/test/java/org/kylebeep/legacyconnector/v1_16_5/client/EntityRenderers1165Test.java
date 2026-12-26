package org.kylebeep.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Layers a 1.16 mod adds to a mob's early renderer move onto each renderer the game builds, without the early one's own layers. */
class EntityRenderers1165Test {
    @Test
    void onlyTheAddedLayersMoveAndOnlyOnce() {
        List<String> early = List.of("armor", "elytra", "mod1", "mod2");
        List<String> game = new ArrayList<>(List.of("armor'", "elytra'"));
        assertTrue(EntityRenderers1165.addMissing(early, 2, game));
        assertEquals(List.of("armor'", "elytra'", "mod1", "mod2"), game);
        assertTrue(EntityRenderers1165.addMissing(early, 2, game));
        assertEquals(4, game.size());
        // the next reload's renderer gets them again
        List<String> next = new ArrayList<>(List.of("armor''"));
        assertTrue(EntityRenderers1165.addMissing(early, 2, next));
        assertEquals(List.of("armor''", "mod1", "mod2"), next);
    }

    @Test
    void aRendererWithoutAddedLayersIsLeftAlone() {
        List<String> game = new ArrayList<>();
        assertFalse(EntityRenderers1165.addMissing(List.of("armor"), 1, game));
        assertTrue(game.isEmpty());
    }
}
