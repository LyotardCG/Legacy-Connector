package org.kylebeep.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** What the answers of hooked 1.20.1 enchantment getters make of the modern values. */
class EnchantmentQueries1201Test {
    @Test
    void onlyTheHooksDifferenceCounts() {
        assertEquals(0.75, EnchantmentQueries1201.changed(0.5, 0.5F, 0.75F), 1.0e-6);
        double modern = 0.1 + 0.2; // control: an unchanged answer leaves the modern value alone, to the last bit
        assertEquals(modern, EnchantmentQueries1201.changed(modern, (float) modern, (float) modern));
    }

    @Test
    void theBlastPushesAsFarAsTheHookLeaves() {
        assertEquals(1.0, EnchantmentQueries1201.resistance(0.0, 0.8, 0.8, 0.0), 1.0e-9); // the hook answers no knockback
        assertEquals(0.5, EnchantmentQueries1201.resistance(0.3, 0.8, 0.56, 0.4), 1.0e-9);
        assertEquals(0.3, EnchantmentQueries1201.resistance(0.3, 0.8, 0.56, 0.56)); // control
    }
}
