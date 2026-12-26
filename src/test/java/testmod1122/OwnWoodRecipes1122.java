package testmod1122;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryCrafting;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.IRecipe;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.Ingredient;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.common.crafting.IShapedRecipe;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;

/** A mod with its own planks, which are "plankWood" too: in the recipe event it keeps the game's recipes of the same shape from taking them. */
public final class OwnWoodRecipes1122 {
    private OwnWoodRecipes1122() {}

    /** The game's recipe, except where the mod's own fits. */
    public static class Yielding extends IForgeRegistryEntry.Impl<IRecipe> implements IShapedRecipe {
        private final IRecipe own;
        private final IShapedRecipe game;

        Yielding(IRecipe own, IShapedRecipe game) {
            this.own = own;
            this.game = game;
        }

        @Override
        public boolean matches(InventoryCrafting inv, World world) {
            return !own.matches(inv, world) && game.matches(inv, world);
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            return game.getCraftingResult(inv);
        }

        @Override
        public boolean canFit(int width, int height) {
            return game.canFit(width, height);
        }

        @Override
        public ItemStack getRecipeOutput() {
            return game.getRecipeOutput();
        }

        @Override
        public NonNullList<Ingredient> getIngredients() {
            return game.getIngredients();
        }

        @Override
        public int getRecipeWidth() {
            return game.getRecipeWidth();
        }

        @Override
        public int getRecipeHeight() {
            return game.getRecipeHeight();
        }
    }

    /** The recipe event's handler; the game's recipes it replaced. */
    public static List<IRecipe> yieldTo(IShapedRecipe own, IForgeRegistry<IRecipe> registry) {
        List<IShapedRecipe> inTheWay = new ArrayList<>();
        for (IRecipe r : registry) {
            if (r == own || r.isDynamic() || !(r instanceof IShapedRecipe s) || !"minecraft".equals(r.getRegistryName().getNamespace())) continue;
            if (s.getRecipeWidth() == own.getRecipeWidth() && s.getRecipeHeight() == own.getRecipeHeight() && takesAll(s, own)) inTheWay.add(s);
        }
        for (IShapedRecipe game : inTheWay) {
            var yielding = new Yielding(own, game);
            yielding.setRegistryName(game.getRegistryName());
            registry.register(yielding);
        }
        return new ArrayList<>(inTheWay);
    }

    private static boolean takesAll(IRecipe game, IRecipe own) {
        for (int i = 0; i < own.getIngredients().size(); i++) {
            boolean any = false;
            for (ItemStack stack : own.getIngredients().get(i).getMatchingStacks()) any |= game.getIngredients().get(i).apply(stack);
            if (!any) return false;
        }
        return true;
    }
}
