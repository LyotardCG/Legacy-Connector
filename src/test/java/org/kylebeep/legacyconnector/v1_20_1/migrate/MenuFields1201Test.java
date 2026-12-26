package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** The smithing menu's recipe field is found under its 1.21.1 name and type; no menu answers no recipe. */
class MenuFields1201Test {
    @Test
    void theSelectedRecipeFieldResolves() throws ReflectiveOperationException {
        var f = MenuFields1201.class.getDeclaredField("SELECTED_RECIPE");
        f.setAccessible(true);
        assertNotNull(f.get(null));
        assertNull(MenuFields1201.selectedRecipe(null));
    }

    /** Which recipe the smithing menu makes when a mod wrote the field, changed the local, or did neither. */
    @Test
    void theRecipeAModPutInTheFieldIsMade() {
        assertEquals("first", MenuFields1201.chosen("first", "first", "first"));
        assertEquals("field", MenuFields1201.chosen("first", "field", "first"));
        assertEquals("local", MenuFields1201.chosen("local", "first", "first"));
        assertEquals("first", MenuFields1201.chosen("first", null, "first"));
        assertEquals("local", MenuFields1201.chosen("local", "last time's", null), "another mod picks the recipe: the field is not a choice");
    }
}
