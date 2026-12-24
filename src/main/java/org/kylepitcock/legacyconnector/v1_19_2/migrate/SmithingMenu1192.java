package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MenuFields1201;

/**
 * 1.19.2's {@code SmithingMenu.selectedRecipe} was an {@code UpgradeRecipe} (forwarded as {@code SmithingTransformRecipe}); a mixin's shadow of it reads
 * the menu's recipe when it is one ({@link MenuFields1201#selectedRecipe}), else null, as 1.19.2 had no other kind.
 */
public final class SmithingMenu1192 {
    private SmithingMenu1192() {
    }

    public static SmithingTransformRecipe selectedRecipe(SmithingMenu menu) {
        return MenuFields1201.selectedRecipe(menu) instanceof SmithingTransformRecipe recipe ? recipe : null;
    }

    /** A write of the 1.19.2 field: the menu keeps the recipe's holder ({@link MenuFields1201#setSelectedRecipe}). */
    public static void setSelectedRecipe(SmithingMenu menu, SmithingTransformRecipe recipe) {
        MenuFields1201.setSelectedRecipe(menu, recipe);
    }
}
