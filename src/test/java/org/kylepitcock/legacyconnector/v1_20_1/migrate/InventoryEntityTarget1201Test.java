package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The old arguments of 1.16-1.19's renderEntityInInventory, rebuilt from 1.21.1's inventory call (box 26..75 x 8..78 of the screen, scale 30). */
class InventoryEntityTarget1201Test {
    @Test
    void centreAndMouseAsTheOldCallGaveThem() {
        assertEquals(50, InventoryEntityTarget1201.centre(26, 75));
        // 1.16 passed (x - mouseX); 1.21.1 turns by the same arctangent of (centre - mouse)
        assertEquals(50.5F - 10.0F, InventoryEntityTarget1201.towards(26, 75, 10.0F), 0.0F);
        assertEquals(43.0F - 100.0F, InventoryEntityTarget1201.towards(8, 78, 100.0F), 0.0F);
    }

    @Test
    void feetWithoutAnEntityAreTheBoxCentre() {
        assertEquals(43, InventoryEntityTarget1201.feet(8, 78, 30, 0.0625F, null));
    }
}
