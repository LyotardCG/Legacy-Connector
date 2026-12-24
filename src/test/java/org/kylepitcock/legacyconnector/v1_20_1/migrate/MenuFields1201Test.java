package org.kylepitcock.legacyconnector.v1_20_1.migrate;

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
}
