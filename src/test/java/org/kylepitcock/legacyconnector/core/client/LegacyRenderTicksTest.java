package org.kylepitcock.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Issue 501: legacy FML posted no render tick while a world was being loaded, so its handlers never saw a world without a render view entity.
 * Frames 1.21.1 draws inside setLevel and disconnect (a level, no camera entity yet) post none.
 */
class LegacyRenderTicksTest {
    @Test
    void onlyALevelWithoutACameraIsATransition() {
        assertTrue(LegacyRenderTicks.transition(true, false), "a world change in progress");
        assertFalse(LegacyRenderTicks.transition(true, true), "an ordinary frame in a world");
        assertFalse(LegacyRenderTicks.transition(false, false), "the title screen and menus: legacy posted render ticks there");
        assertFalse(LegacyRenderTicks.transition(false, true));
    }
}
