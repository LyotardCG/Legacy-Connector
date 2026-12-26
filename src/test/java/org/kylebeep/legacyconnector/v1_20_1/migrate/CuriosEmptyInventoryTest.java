package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

/** A player without Curios slots (1.21.1 Curios answers no inventory) gets an empty one, as 1.20.1 Curios gave every player. */
class CuriosEmptyInventoryTest {
    @Test
    void everyQueryAnswersNothing() {
        ICuriosItemHandler empty = CuriosCompat.emptyInventory(null);
        assertTrue(empty.getCurios().isEmpty());
        assertTrue(empty.getStacksHandler("ring").isEmpty());
        assertEquals(0, empty.getSlots());
        assertFalse(empty.isEquipped(stack -> true));
        assertNull(empty.getWearer());
        // getEquippedCurios answers an ItemStackHandler of no slots; ItemStack needs the game's bootstrap, so it is not asked here
    }

    @Test
    void aTooltipListTakesMoreLinesAndLeavesTheOriginalAlone() {
        java.util.List<String> fixed = java.util.List.of("a");
        @SuppressWarnings("unchecked") java.util.List<Object> lines = (java.util.List<Object>) CuriosCompat.mutable(fixed);
        lines.add("b");
        assertEquals(java.util.List.of("a", "b"), lines);
        assertEquals(java.util.List.of("a"), fixed);
    }
}
