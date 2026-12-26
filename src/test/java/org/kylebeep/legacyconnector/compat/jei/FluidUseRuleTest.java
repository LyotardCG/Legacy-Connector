package org.kylebeep.legacyconnector.compat.jei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.kylebeep.legacyconnector.compat.jei.FluidUseRule.Part.CONTAINER;
import static org.kylebeep.legacyconnector.compat.jei.FluidUseRule.Part.OTHER;
import static org.kylebeep.legacyconnector.compat.jei.FluidUseRule.Part.OTHER_FLUID;
import static org.kylebeep.legacyconnector.compat.jei.FluidUseRule.Part.SAME_FLUID;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.compat.jei.FluidUseRule.Part;
import org.kylebeep.legacyconnector.compat.jei.FluidUseRule.Recipe;

class FluidUseRuleTest {
    private static Recipe recipe(List<Part> in, List<Part> made) {
        return new Recipe(in, made);
    }

    private static boolean used(Recipe... recipes) {
        return FluidUseRule.usedBeyondContainerMoves(List.of(recipes));
    }

    @Test
    void bucketAndBottleFillsAndEmptiesAreContainerMoves() {
        // transposer fill: empty bottle + fluid -> filled bottle; empty: filled bottle -> empty bottle + fluid; bucket <-> tank
        assertFalse(used(recipe(List.of(CONTAINER, SAME_FLUID), List.of(CONTAINER)), recipe(List.of(CONTAINER), List.of(CONTAINER, SAME_FLUID)),
                recipe(List.of(CONTAINER), List.of(SAME_FLUID))));
    }

    /** Thermal's Fluid Transposer: one recipe per tank item (and one for all florbs) whose slots cycle through every registered fluid. */
    @Test
    void aPageOfOneContainerWithEveryFluidIsAContainerMove() {
        assertFalse(used(recipe(List.of(CONTAINER, CONTAINER, CONTAINER, OTHER_FLUID, SAME_FLUID, OTHER_FLUID), List.of(CONTAINER, CONTAINER, CONTAINER))));
        assertFalse(used(recipe(List.of(CONTAINER, CONTAINER), List.of(CONTAINER, CONTAINER, OTHER_FLUID, SAME_FLUID))));
        // a filled bucket without a tank of its own (milk) is another fluid's entry
        assertFalse(used(recipe(List.of(CONTAINER, CONTAINER, OTHER_FLUID, SAME_FLUID), List.of(CONTAINER, OTHER))));
        assertFalse(used(recipe(List.of(CONTAINER, OTHER), List.of(CONTAINER, OTHER_FLUID, SAME_FLUID))));
    }

    @Test
    void aRecipeMakingItFromItemsOrTurningItIntoAnItemIsARealUse() {
        assertTrue(used(recipe(List.of(CONTAINER), List.of(SAME_FLUID)), recipe(List.of(SAME_FLUID), List.of(OTHER))));
        assertTrue(used(recipe(List.of(OTHER, SAME_FLUID), List.of(OTHER))));
        assertTrue(used(recipe(List.of(OTHER), List.of(SAME_FLUID))));
    }

    @Test
    void anotherFluidInTheRecipeIsARealUse() {
        assertTrue(used(recipe(List.of(OTHER, OTHER_FLUID), List.of(SAME_FLUID)))); // water + nether wart -> the fluid
        assertTrue(used(recipe(List.of(SAME_FLUID), List.of(OTHER_FLUID)))); // refining
        assertTrue(used(recipe(List.of(SAME_FLUID, OTHER_FLUID), List.of(OTHER)))); // an alloy
        assertTrue(used(recipe(List.of(SAME_FLUID, OTHER_FLUID), List.of()))); // a fuel page of several fluids
        assertTrue(used(recipe(List.of(CONTAINER, OTHER, SAME_FLUID, OTHER_FLUID), List.of(CONTAINER)))); // an ingredient beside the container
        assertTrue(used(recipe(List.of(CONTAINER, OTHER_FLUID), List.of(CONTAINER, SAME_FLUID)))); // one fluid into the other
    }

    @Test
    void anItemThatComesBackFilledIsAContainer() {
        assertEquals(Set.of("florb"), FluidUseRule.onBothSides(List.of("florb"), List.of("florb")));
        assertEquals(Set.of(), FluidUseRule.onBothSides(List.of("nether_wart"), List.of("cake")));
        assertEquals(Set.of(), FluidUseRule.onBothSides(List.of("gunpowder"), List.of()));
    }

    @Test
    void noRecipesIsNoUse() {
        assertFalse(used());
    }
}
