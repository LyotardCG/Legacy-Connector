package org.kylebeep.legacyconnector.compat.kubejs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import legacyconnector.v1_12_2.crafttweaker.api.item.IIngredient;
import legacyconnector.v1_12_2.crafttweaker.api.item.IItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A script's {@code a | b} handed to a 1.12.2 add-on's handler. */
class ShimAlternatives1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void alternativesAreOneIngredient() {
        var either = new ZOr(List.of(new ZOre("gemAlternative", 1), new ZOre("dustAlternative", 2)));
        IIngredient ingredient = assertInstanceOf(IIngredient.class, ShimArgs.toShim(null, either, IIngredient.class));
        assertEquals("<ore:gemAlternative> | <ore:dustAlternative> * 2", ingredient.toCommandString());
        assertSame(JavaMembers.FAIL, ShimArgs.toShim(null, either, IItemStack.class), "a handler that takes one item gets none of several");
    }
}
