package org.kylebeep.legacyconnector.compat.jei;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;

/** A crafting recipe laid out as NEI's crafting page had it. */
class NeiTransferTest {
    private static final String[] A = {"a"}, B = {"b"}, NONE = {};

    @Test
    void shapedRecipesKeepTheirShapeFromTheCorner() {
        assertArrayEquals(new Object[] {A, null, null, B, null, null, null, null, null}, NeiTransfer.grid(List.of(A, B), 1));
        assertArrayEquals(new Object[] {A, null, null, null, B, null, null, null, null}, NeiTransfer.grid(List.of(A, NONE, NONE, B), 2));
    }

    @Test
    void shapelessRecipesFillNeisOrder() {
        assertArrayEquals(new Object[] {A, A, null, B, null, null, null, null, null}, NeiTransfer.grid(List.of(A, A, B), 0));
    }

    @Test
    void aLargerRecipeHasNoPage() {
        assertNull(NeiTransfer.grid(List.of(A, A, A, A), 4));
    }
}
