package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * The id list of mods translated in place (FORGE1201_MODS) must name the containers they load under: the in-place pipeline keeps the jar's own
 * mods.toml id, a reserved one included (a 1.16.5 CC: Tweaked loads as {@code computercraft}, not {@code computercraft_legacy}). Under the renamed id the
 * runtime found no container and skipped the mod for every event it posts itself (its RegistryEvent.Register handlers never ran).
 */
class InPlaceModId1201Test {
    private static LegacyModDecl decl(String id) {
        LegacyModDecl d = new LegacyModDecl();
        d.legacyId = id;
        return d;
    }

    @Test
    void aReservedIdKeepsTheJarsOwnId() {
        LegacyModDecl cc = decl("computercraft");
        assertEquals("computercraft_legacy", cc.fmlId());
        assertEquals("computercraft", cc.inPlaceId());
    }

    @Test
    void anOrdinaryIdIsUnchanged() {
        assertEquals("curios", decl("curios").inPlaceId());
    }

    @Test
    void aSideBySideCopyKeepsItsPlannedId() {
        LegacyModDecl copy = decl("cucumber");
        copy.fmlIdOverride = "cucumber_l1201";
        assertEquals("cucumber_l1201", copy.inPlaceId());
    }
}
