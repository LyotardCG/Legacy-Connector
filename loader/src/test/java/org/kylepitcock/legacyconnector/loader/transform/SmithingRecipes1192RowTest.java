package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

/** 1.19.2 jars list recipes through the stage C helper that leaves out the smithing kinds 1.19.2 did not have; 1.20.1 jars keep the stage D helper. */
class SmithingRecipes1192RowTest {
    private static final String KEY = "net/minecraft/world/item/crafting/RecipeManager.getAllRecipesFor(Lnet/minecraft/world/item/crafting/RecipeType;)Ljava/util/List;";

    @Test
    void the1192ChainUsesTheFilteringHelper() {
        Mc1201Tables.Call c = Mc1201Tables.forSource("1.19.2").calls.get(KEY);
        assertNotNull(c);
        assertEquals("org/kylepitcock/legacyconnector/v1_19_2/migrate/Common1192", c.helper());
        assertEquals("allRecipesFor", c.helperName());
    }

    @Test
    void the1201ChainIsUnchanged() {
        Mc1201Tables.Call c = Mc1201Tables.get().calls.get(KEY);
        assertNotNull(c);
        assertEquals("getAllRecipesFor", c.helperName());
    }
}
