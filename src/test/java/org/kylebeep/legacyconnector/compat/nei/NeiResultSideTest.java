package org.kylebeep.legacyconnector.compat.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import legacyconnector.v1_7_10.codechicken.nei.PositionedStack;
import legacyconnector.v1_7_10.codechicken.nei.recipe.TemplateRecipeHandler;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What a handler lists among its ingredients right of the result: a second input or a by-product, as its own lookups say. */
class NeiResultSideTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        NeiRecipeIdsTest.bootstrap();
    }

    @Test
    void aSecondInputRightOfTheResultStaysAnInput() {
        var recipe = NeiBridge.recipes(new BetweenInputs()).get(0);
        assertEquals(List.of(10, 110), recipe.inputs().stream().map(NeiBridge.Slot::x).toList());
        assertEquals(List.of(60), recipe.outputs().stream().map(NeiBridge.Slot::x).toList());
    }

    @Test
    void aByProductRightOfTheResultIsAnOutput() {
        var recipe = NeiBridge.recipes(new ByProduct()).get(0);
        assertEquals(List.of(10), recipe.inputs().stream().map(NeiBridge.Slot::x).toList());
        assertEquals(List.of(60, 110), recipe.outputs().stream().map(NeiBridge.Slot::x).toList());
    }

    /** Stick and coal make a diamond; the handler answers "uses" of both. */
    public static class BetweenInputs extends TemplateRecipeHandler {
        @Override public String getRecipeName() { return "Example"; }
        @Override public String getGuiTexture() { return null; }
        @Override public String getOverlayIdentifier() { return "side"; }
        @Override public void loadCraftingRecipes(String id, Object... results) { if ("side".equals(id)) add(); else super.loadCraftingRecipes(id, results); }
        @Override public void loadCraftingRecipes(ItemStack result) { if (made(result.getItem())) add(); }
        @Override public void loadUsageRecipes(ItemStack ingredient) { if (used(ingredient.getItem())) add(); }
        @Override public void loadTransferRects() { transferRects.add(new RecipeTransferRect(new java.awt.Rectangle(), "side")); }

        boolean made(Item item) { return item == Items.diamond; }
        boolean used(Item item) { return item == Items.stick || item == Items.coal; }

        private void add() {
            arecipes.add(new CachedRecipe() {
                @Override public List<PositionedStack> getIngredients() { return List.of(at(Items.stick, 10), at(Items.coal, 110)); }
                @Override public PositionedStack getResult() { return at(Items.diamond, 60); }
            });
        }

        private static PositionedStack at(Item item, int x) { return new PositionedStack(new ItemStack(item), x, 20, false); }
    }

    /** The same page, but the coal comes out of the machine. */
    public static class ByProduct extends BetweenInputs {
        @Override boolean made(Item item) { return item == Items.diamond || item == Items.coal; }
        @Override boolean used(Item item) { return item == Items.stick; }
    }
}
