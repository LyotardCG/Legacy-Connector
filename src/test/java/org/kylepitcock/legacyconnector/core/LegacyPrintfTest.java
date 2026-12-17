package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

class LegacyPrintfTest {
    @Test
    void modernTemplatesAreUntouched() {
        String t = "Hello %s and %2$s, 100%%";
        assertSame(t, LegacyPrintf.rewrite(t, new Object[] {"a", "b"}));
        assertSame("no args", LegacyPrintf.rewrite("no args", null));
    }

    @Test
    void numericConversionsBecomeText() {
        assertEquals("Teleported to 1.50 2.00 -3.25",
                LegacyPrintf.rewrite("Teleported to %.2f %.2f %.2f", new Object[] {1.5, 2, -3.25}));
        assertEquals("%1$s killed 3 mobs", LegacyPrintf.rewrite("%s killed %d mobs", new Object[] {"Alex", 3}));
    }

    @Test
    void argumentPositionsSurviveTheRewrite() {
        // %s after a formatted number keeps pointing at its own argument
        assertEquals("7 blocks by %2$s at 50%%", LegacyPrintf.rewrite("%d blocks by %s at 50%%", new Object[] {7, "Steve"}));
        assertEquals("%1$s to The %2$s at 1.0", LegacyPrintf.rewrite("%s to The %2$s at %3$.1f", new Object[] {"p", "End", 1}));
    }

    @Test
    void wrongNumberKindsAreCoerced() {
        assertEquals("12 at 4.00", LegacyPrintf.format("%d at %.2f", 11.6, 4));
        assertEquals("plain", LegacyPrintf.format("plain"));
    }
}
