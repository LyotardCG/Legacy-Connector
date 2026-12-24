package org.kylepitcock.legacyconnector.compat.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Point;
import org.junit.jupiter.api.Test;

/** #293: R / U on a fluid a legacy NEI handler drew on a recipe page. */
class NeiFluidLookupTest {
    @Test
    void recipesOfOnePageSitWhereNeiDrewThem() {
        // Thermal Expansion's tank hit test: the first recipe's tank at guiTop + 19..79, the second's 65 pixels lower
        assertEquals(new Point(5, 16), NeiBridge.recipeOrigin(0, 2));
        assertEquals(new Point(5, 81), NeiBridge.recipeOrigin(1, 2));
        assertEquals(new Point(5, 16), NeiBridge.recipeOrigin(4, 2));
        assertEquals(new Point(5, 81), NeiBridge.recipeOrigin(7, 2));
        assertEquals(new Point(5, 16), NeiBridge.recipeOrigin(3, 1));
        assertEquals(new Point(5, 16), NeiBridge.recipeOrigin(-1, 2));
    }

    @Test
    void aSharedIconStandsForTheFluidItIsNamedAfter() {
        String icon = "minecraft:block/water_still";
        // another mod's fluid that reuses the water texture, listed before water and with a lower id: water still wins
        assertTrue(NeiBridge.iconOwnerReplaces(icon, "water", 1, "dirtywater", 0));
        assertFalse(NeiBridge.iconOwnerReplaces(icon, "dirtywater", 0, "water", 1));
        assertFalse(NeiBridge.iconOwnerReplaces("minecraft:block/water_flow", "steam", 5, "water", 1));
    }

    @Test
    void otherwiseTheFirstRegisteredFluidKeepsIt() {
        String icon = "somemod:fluids/goo";
        assertTrue(NeiBridge.iconOwnerReplaces(icon, "slime", 3, "ooze", 9));
        assertFalse(NeiBridge.iconOwnerReplaces(icon, "ooze", 9, "slime", 3));
        assertFalse(NeiBridge.iconOwnerReplaces(icon, "ooze", -1, "slime", 3));
    }
}
