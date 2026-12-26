package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

class StaticFields1122Test {
    private static String kept = "a";
    private String own = "b";

    @BeforeAll static void boot() {
        GameForTests.boot();
    }

    @Test void aStaticFieldNeedsNoTarget() {
        assertEquals("a", Fields1122.get(StaticFields1122Test.class, null, "kept"));
        Fields1122.set(StaticFields1122Test.class, null, "kept", "c");
        assertEquals("c", kept);
        kept = "a";
        assertNull(Fields1122.get(StaticFields1122Test.class, null, "own"));
        Fields1122.set(StaticFields1122Test.class, null, "own", "x");
        assertEquals("b", own);
    }

    /** {@code GuiMainMenu.panoramaTimer}: a mod copies it into its own title screen. */
    @Test void thePanoramaTurns() {
        float before = TitlePanorama1122.ticks();
        TitlePanorama1122.setTicks(90);
        assertEquals(90.0F, TitlePanorama1122.ticks(), 0.01F);
        TitlePanorama1122.setTicks((int) before);
    }
}
