package org.kylepitcock.legacyconnector.compat.jei;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NeverNamedItemTest {
    @Test
    void anUnnamedBlockWithoutATabIsTechnical() {
        assertTrue(LegacyConnectorJeiPlugin.neverNamed("tile.null", false));
        assertTrue(LegacyConnectorJeiPlugin.neverNamed("item.null", false));
    }

    @Test
    void aNamedItemIsNeverHiddenEvenWithoutALangEntryOrATab() {
        assertFalse(LegacyConnectorJeiPlugin.neverNamed("tile.rpbatbox", false));
        assertFalse(LegacyConnectorJeiPlugin.neverNamed("item.someThing", false));
        assertFalse(LegacyConnectorJeiPlugin.neverNamed(null, false));
        assertFalse(LegacyConnectorJeiPlugin.neverNamed("tile.null", true));
    }
}
