package org.kylepitcock.legacyconnector.core.crossversion;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The fills' {@code init} classes run when the loader counted the older mod as loaded for the add-ons' family. */
class CrossFillsInitTest {
    private static final String[] ROW = "api\t1.12.2\tvazkii/botania/api/BotaniaAPI\t1.7.10:botania".split("\t");

    @Test
    void theRowAppliesWhenTheAddOnsFamilyCountsTheModAsLoaded() {
        assertTrue(CrossFills.apiActive(ROW, "1.12.2", "1.12.2:botania"), "the loader's pairs name the calling family");
        assertTrue(CrossFills.apiActive(ROW, "1.12.2", "1.12.2:thaumcraft,1.12.2:botania"));
    }

    @Test
    void notForAnotherFamilyOrWhenTheModDoesNotFit() {
        assertFalse(CrossFills.apiActive(ROW, "1.7.10", "1.12.2:botania"));
        assertFalse(CrossFills.apiActive(ROW, "1.12.2", ""));
        assertFalse(CrossFills.apiActive(ROW, "1.12.2", "1.12.2:botaniatweaks"), "a whole id, not a prefix");
    }
}
