package org.kylebeep.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** When the 1.20.1 runtime starts: with translated mods of either loader, never without one. */
class RuntimeStart1201Test {
    @Test
    void eitherLoadersModsStartIt() {
        assertTrue(Forge1201Runtime.needed("tetra", ""));
        assertTrue(Forge1201Runtime.needed("", "mcdw"), "Fabric mods alone");
        assertTrue(Forge1201Runtime.needed("tetra", "mcdw"));
    }

    @Test
    void nothingStartsWithoutATranslatedMod() {
        assertFalse(Forge1201Runtime.needed("", ""));
        assertFalse(Forge1201Runtime.needed(" ", ","));
        assertFalse(Forge1201Runtime.needed(), "the flags of this test run are empty");
        assertTrue(Forge1201Runtime.contentModIds().isEmpty());
    }
}
