package org.kylebeep.legacyconnector.core;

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

    /** Biomancy (#728): "+25% Acid Resistance" was shown as "+25NULLcid Resistance". */
    @Test
    void aPercentSignInASentenceIsNoConversion() {
        String t = "+15% Resistance to harmful Status-Effects\n +25% Injection Success\n -25% Acid Damage";
        assertEquals(t.replace("%", "%%"), LegacyPrintf.rewrite(t, new Object[0]));
        assertEquals("5%% of %1$s, 10%% damage, %2$s", LegacyPrintf.rewrite("5% of %s, 10% damage, %s", new Object[] {"a", 7}));
        assertEquals("up 5%%, %1$s", LegacyPrintf.rewrite("up 5%, %s", new Object[] {"a"}));
        assertEquals("50%%-damage", LegacyPrintf.rewrite("50%-damage", new Object[] {3}));
        assertEquals("+25% Acid", LegacyPrintf.format("+25% Acid"));
        assertEquals("at  5 now", LegacyPrintf.rewrite("at % d now", new Object[] {5}));
    }
}
