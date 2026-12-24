package org.kylepitcock.legacyconnector.compat.jei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import org.junit.jupiter.api.Test;

/**
 * JEI's uid of a fluid stack without subtype data is the fluid itself, and its hide check also matches a stack's grouping uid (the fluid): hiding
 * the bare stack of a placeholder fluid hid every tagged stack of it (#311). The bare placeholder therefore has a subtype of its own.
 */
class PlaceholderFluidSubtypeTest {
    @Test
    void bareStackOfAPlaceholderFluidIsNotThePlainFluid() {
        assertEquals(LegacyConnectorJeiPlugin.UNTAGGED, LegacyConnectorJeiPlugin.fluidSubtype(true, null));
        assertNotEquals(IIngredientSubtypeInterpreter.NONE, LegacyConnectorJeiPlugin.fluidSubtype(true, null));
    }

    @Test
    void taggedStacksKeepTheirTagAndOrdinaryFluidsStayPlain() {
        assertEquals("{Potion:\"minecraft:healing\"}", LegacyConnectorJeiPlugin.fluidSubtype(true, "{Potion:\"minecraft:healing\"}"));
        assertEquals("{Potion:\"minecraft:healing\"}", LegacyConnectorJeiPlugin.fluidSubtype(false, "{Potion:\"minecraft:healing\"}"));
        assertEquals(IIngredientSubtypeInterpreter.NONE, LegacyConnectorJeiPlugin.fluidSubtype(false, null));
    }
}
