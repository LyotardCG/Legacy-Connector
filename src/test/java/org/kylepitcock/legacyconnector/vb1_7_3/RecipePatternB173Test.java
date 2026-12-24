package org.kylepitcock.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import org.junit.jupiter.api.Test;

/** Beta's CraftingManager.addRecipe: a pattern character with no ingredient is an empty slot, not a reason to drop the recipe. */
class RecipePatternB173Test {
    @Test
    void definedCharactersStay() {
        assertEquals("ILI", RecipesB173.keptRow("ILI", Set.of('I', 'L')));
    }

    @Test
    void anUndefinedCharacterIsAnEmptySlot() {
        assertEquals(" G ", RecipesB173.keptRow("CGC", Set.of('I', 'L', 'G')));
    }

    @Test
    void caseMatters() {
        assertEquals(" D ", RecipesB173.keptRow("cDc", Set.of('C', 'D')));
    }

    @Test
    void spacesStaySpaces() {
        assertEquals("  M", RecipesB173.keptRow("  M", Set.of('M')));
    }
}
