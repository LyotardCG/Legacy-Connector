package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

class Professions1122Test {
    /** The class under test names vanilla professions in a constant: without a booted game it fails, and so does every later test that boots one. */
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aCareerWithoutATranslationIsNamedAfterItsId() {
        assertEquals("Jammer", Professions1122.readable("actuallyadditions.jammer"));
        assertEquals("Jam Seller", Professions1122.readable("jam_seller"));
        assertEquals("Stable Hand", Professions1122.readable("stableHand"));
        assertEquals("Villager", Professions1122.readable(""));
    }
}
