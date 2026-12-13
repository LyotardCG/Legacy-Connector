package org.kylepitcock.legacyconnector.compat.nei;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.codechicken.nei.recipe.IRecipeHandler;
import legacyconnector.v1_7_10.codechicken.nei.recipe.ShapelessRecipeHandler;
import org.junit.jupiter.api.Test;

/** NEI's shapeless layout: the stackorder table add-on handlers index, and the positions the shim's own cached recipe takes from it. */
class ShapelessLayoutTest {
    @Test
    void stackorderIsNeisTable() {
        var handler = new ShapelessRecipeHandler();
        assertArrayEquals(new int[][] {{0, 0}, {1, 0}, {0, 1}, {1, 1}, {0, 2}, {1, 2}, {2, 0}, {2, 1}, {2, 2}}, handler.stackorder);
    }

    @Test
    void ingredientsFollowTheTable() {
        var handler = new ShapelessRecipeHandler();
        var recipe = handler.new CachedShapelessRecipe();
        List<Object> items = new ArrayList<>();
        for (int i = 0; i < 9; i++) items.add(List.of());
        recipe.setIngredients(items);
        assertEquals(9, recipe.ingredients.size());
        for (int i = 0; i < 9; i++) {
            assertEquals(25 + handler.stackorder[i][0] * 18, recipe.ingredients.get(i).relx, "x of ingredient " + i);
            assertEquals(6 + handler.stackorder[i][1] * 18, recipe.ingredients.get(i).rely, "y of ingredient " + i);
        }
    }

    @Test
    void anyHandlerAnswersAnOverlayIdentifier() throws Exception {
        assertTrue(IRecipeHandler.class.getMethod("getOverlayIdentifier").isDefault());
        assertNull(IRecipeHandler.class.getMethod("getOverlayIdentifier").invoke(java.lang.reflect.Proxy.newProxyInstance(
                IRecipeHandler.class.getClassLoader(), new Class<?>[] {IRecipeHandler.class},
                (proxy, method, args) -> method.isDefault() ? java.lang.reflect.InvocationHandler.invokeDefault(proxy, method, args) : null)));
    }
}
