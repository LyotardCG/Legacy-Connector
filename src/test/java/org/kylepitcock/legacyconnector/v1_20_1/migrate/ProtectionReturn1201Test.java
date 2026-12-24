package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** getDamageProtection's return for a 1.20.1 handler: the whole number it sees, and its change put back onto 1.21.1's float. */
class ProtectionReturn1201Test {
    @Test
    void aHandlersChangeKeepsTheOriginalsFraction() {
        assertEquals(5, MixinTargetCompat.wholeProtection(5.5F));
        assertEquals(7.5F, (Float) MixinTargetCompat.protectionWithFraction(7, 5.5F), 1e-6F);
        assertEquals(5.5F, (Float) MixinTargetCompat.protectionWithFraction(5, 5.5F), 1e-6F, "an unchanged value keeps the fraction");
        assertEquals(0, MixinTargetCompat.wholeProtection(null));
    }
}
