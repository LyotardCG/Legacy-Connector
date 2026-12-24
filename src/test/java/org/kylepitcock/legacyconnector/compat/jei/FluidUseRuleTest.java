package org.kylepitcock.legacyconnector.compat.jei;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.compat.jei.FluidUseRule.Part;

class FluidUseRuleTest {
    @Test
    void bucketAndBottleFillsAndEmptiesAreContainerMoves() {
        // transposer fill: empty bottle + fluid -> filled bottle; empty: filled bottle -> empty bottle + fluid; bucket <-> tank
        var fill = List.of(Part.CONTAINER, Part.SAME_FLUID, Part.CONTAINER);
        var empty = List.of(Part.CONTAINER, Part.CONTAINER, Part.SAME_FLUID);
        var bucket = List.of(Part.CONTAINER, Part.SAME_FLUID);
        assertFalse(FluidUseRule.usedBeyondContainerMoves(List.of(fill, empty, bucket)));
    }

    @Test
    void aRecipeMakingItFromItemsOrTurningItIntoAnItemIsARealUse() {
        var brew = List.of(Part.OTHER, Part.SAME_FLUID); // an item and the fluid make something that is not a container
        var imbue = List.of(Part.OTHER, Part.OTHER, Part.SAME_FLUID);
        assertTrue(FluidUseRule.usedBeyondContainerMoves(List.of(List.of(Part.CONTAINER, Part.SAME_FLUID), brew)));
        assertTrue(FluidUseRule.usedBeyondContainerMoves(List.of(imbue)));
    }

    @Test
    void anotherFluidInTheRecipeIsARealUse() {
        // water + nether wart -> potion fluid: the other fluid and the item are not containers of the placeholder
        assertTrue(FluidUseRule.usedBeyondContainerMoves(List.of(List.of(Part.OTHER, Part.OTHER, Part.SAME_FLUID))));
    }

    @Test
    void noRecipesIsNoUse() {
        assertFalse(FluidUseRule.usedBeyondContainerMoves(List.of()));
    }
}
