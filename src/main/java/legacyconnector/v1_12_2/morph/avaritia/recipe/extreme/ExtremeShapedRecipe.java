package legacyconnector.v1_12_2.morph.avaritia.recipe.extreme;

import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryCrafting;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.Ingredient;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.common.crafting.CraftingHelper.ShapedPrimer;

/**
 * A pattern for the 9x9 table. Put into {@code AvaritiaRecipeManager.EXTREME_RECIPES} it becomes a recipe of the native table, whose patterns always fit
 * mirrored as well: {@link #setMirrored} false holds for {@link #matches} only.
 */
public class ExtremeShapedRecipe extends ExtremeRecipeBase {
    private static final int SIZE = 9;

    protected ItemStack output;
    protected NonNullList<Ingredient> input;
    protected int width;
    protected int height;
    protected boolean mirrored;

    public ExtremeShapedRecipe(ItemStack result, ShapedPrimer primer) {
        output = result.copy();
        width = primer.width;
        height = primer.height;
        input = primer.input;
        mirrored = primer.mirrored;
    }

    public void setMirrored(boolean mirror) {
        mirrored = mirror;
    }

    @Override public ItemStack getRecipeOutput() { return output.copy(); }
    @Override public NonNullList<Ingredient> getIngredients() { return input; }
    @Override public boolean isShapedRecipe() { return true; }
    @Override public int getWidth() { return width; }
    @Override public int getHeight() { return height; }

    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        for (int x = 0; x <= SIZE - width; x++) {
            for (int y = 0; y <= SIZE - height; y++) if (checkMatch(inv, x, y, false) || mirrored && checkMatch(inv, x, y, true)) return true;
        }
        return false;
    }

    protected boolean checkMatch(InventoryCrafting inv, int startX, int startY, boolean mirror) {
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                int column = x - startX, row = y - startY;
                boolean inside = column >= 0 && row >= 0 && column < width && row < height;
                Ingredient wanted = inside ? input.get((mirror ? width - column - 1 : column) + row * width) : Ingredient.EMPTY;
                if (!wanted.apply(inv.getStackInRowAndColumn(x, y))) return false;
            }
        }
        return true;
    }
}
