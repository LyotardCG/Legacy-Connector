package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.crafting.Ingredient;
import org.junit.jupiter.api.Test;

class RecipeIngredientsGuardTest {
    @Test
    void aRecipeWhoseIngredientsThrowReadsAsEmpty() {
        NonNullList<Ingredient> got = RecipeCompat.guardedIngredients(RecipeIngredientsGuardTest.class, () -> {
            throw new NullPointerException("a slot of another mod's recipe is null");
        });
        assertTrue(got.isEmpty());
    }

    @Test
    void aGoodListIsPassedThrough() {
        NonNullList<Ingredient> list = NonNullList.create();
        assertSame(list, RecipeCompat.guardedIngredients(RecipeIngredientsGuardTest.class, () -> list));
    }
}
