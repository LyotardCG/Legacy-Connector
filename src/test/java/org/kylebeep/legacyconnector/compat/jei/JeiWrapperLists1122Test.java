package org.kylebeep.legacyconnector.compat.jei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import legacyconnector.v1_12_2.mezz.jei.api.IGuiHelper;
import legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.crafting.ShapedRecipesWrapper;
import legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.crafting.ShapelessRecipeWrapper;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.ShapedRecipes;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.ShapelessRecipes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The recipe wrappers of older JEI builds, built as mods for 1.9.4 to 1.11.2 did, answer their recipe's lists. */
class JeiWrapperLists1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static ItemStack stick() {
        return new ItemStack(Item.getByNameOrId("minecraft:stick"));
    }

    @Test
    void inputsAndOutputOfTheRecipe() {
        ItemStack out = new ItemStack(Item.getByNameOrId("minecraft:apple"));
        var shapeless = new ShapelessRecipeWrapper((IGuiHelper) null, new ShapelessRecipes(out, List.of(stick(), stick())));
        assertEquals(2, shapeless.getInputs().size());
        assertSame(out, shapeless.getOutputs().get(0));
        var shaped = new ShapedRecipesWrapper(new ShapedRecipes(1, 2, new ItemStack[] {stick(), stick()}, out));
        assertEquals(2, shaped.getInputs().size());
        assertSame(out, shaped.getOutputs().get(0));
    }
}
