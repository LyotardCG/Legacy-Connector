package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** What a click writes without telling the clients (flag 2) is sent, or the clicking player's client takes its own copy back (#667). */
class ClickAimTest {
    @Test void onlyAClicksSilentWritesNeedSending() {
        assertTrue(ClickAim.unconfirmed(true, 1, false), "neighbours told, clients not (MalisisCore's cells)");
        assertTrue(ClickAim.unconfirmed(true, 0, false));
        assertFalse(ClickAim.unconfirmed(true, 3, false), "the game sends it already");
        assertFalse(ClickAim.unconfirmed(true, 2, false));
        assertFalse(ClickAim.unconfirmed(false, 1, false), "outside a click a silent write stays silent, as the mod asked");
        assertTrue(ClickAim.unconfirmed(true, 3, true), "recorded for the placement event: the game sends it only if the use succeeds (#721)");
    }

    @Test void aPredictedPacketIsAClickUntilItsHandlerEnds() {
        assertFalse(ClickAim.clicking());
        boolean[] inside = new boolean[2];
        ClickAim.predicted(() -> {
            ClickAim.predicted(() -> inside[0] = ClickAim.clicking());
            inside[1] = ClickAim.clicking();
        });
        assertTrue(inside[0] && inside[1]);
        assertFalse(ClickAim.clicking());
        try {
            ClickAim.predicted(() -> { throw new IllegalStateException(); });   // the network thread's first pass always ends so
        } catch (IllegalStateException expected) {
        }
        assertFalse(ClickAim.clicking());
    }
}
