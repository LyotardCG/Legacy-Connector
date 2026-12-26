package org.kylebeep.legacyconnector.v1_8_9.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** 1.9 renumbered the level events: a 1.8 mod's record event must not become an iron door. */
class LevelEvents189Test {
    @Test void theSoundsMoved() {
        assertEquals(1010, Redirects189.levelEvent(1005), "record");
        assertEquals(1019, Redirects189.levelEvent(1010), "zombie at a door, not a record");
        assertEquals(1031, Redirects189.levelEvent(1022), "anvil");
    }

    @Test void theOthersStayed() {
        assertEquals(1000, Redirects189.levelEvent(1000));
        assertEquals(2001, Redirects189.levelEvent(2001), "block break");
        assertEquals(2005, Redirects189.levelEvent(2005), "bone meal");
    }
}
