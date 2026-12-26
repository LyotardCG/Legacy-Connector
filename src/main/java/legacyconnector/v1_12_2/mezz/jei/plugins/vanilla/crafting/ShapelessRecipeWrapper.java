package legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.crafting;

/** JEI 4 (Minecraft 1.12.2) internals some plugins build on: the wrapper of a vanilla-style crafting recipe. Legacy plugins run on the modern JEI through org.kylebeep.legacyconnector.compat.jei.Jei1122Bridge. */
public class ShapelessRecipeWrapper implements legacyconnector.v1_12_2.mezz.jei.api.recipe.wrapper.ICraftingRecipeWrapper {
    protected final legacyconnector.v1_12_2.net.minecraft.item.crafting.IRecipe recipe;

    public ShapelessRecipeWrapper(legacyconnector.v1_12_2.mezz.jei.api.IJeiHelpers jeiHelpers, legacyconnector.v1_12_2.net.minecraft.item.crafting.IRecipe recipe) {
        this.recipe = recipe;
    }

    // the constructors of the two wrappers this one replaced (JEI for 1.9.4 to 1.11.2)

    public ShapelessRecipeWrapper(legacyconnector.v1_12_2.net.minecraft.item.crafting.ShapelessRecipes recipe) {
        this.recipe = recipe;
    }

    public ShapelessRecipeWrapper(legacyconnector.v1_12_2.net.minecraftforge.oredict.ShapelessOreRecipe recipe) {
        this.recipe = recipe;
    }

    public ShapelessRecipeWrapper(legacyconnector.v1_12_2.mezz.jei.api.IGuiHelper guiHelper, legacyconnector.v1_12_2.net.minecraft.item.crafting.ShapelessRecipes recipe) {
        this.recipe = recipe;
    }

    public ShapelessRecipeWrapper(legacyconnector.v1_12_2.mezz.jei.api.IGuiHelper guiHelper, legacyconnector.v1_12_2.net.minecraftforge.oredict.ShapelessOreRecipe recipe) {
        this.recipe = recipe;
    }

    public ShapelessRecipeWrapper(legacyconnector.v1_12_2.mezz.jei.api.IJeiHelpers jeiHelpers, legacyconnector.v1_12_2.net.minecraftforge.oredict.ShapelessOreRecipe recipe) {
        this.recipe = recipe;
    }

    /** JEI 2 and 3: one entry per slot; mods' own wrappers pass these on. */
    @Override
    public java.util.List getInputs() {
        return new java.util.ArrayList<>(recipe.getIngredients());
    }

    @Override
    public java.util.List getOutputs() {
        return java.util.List.of(recipe.getRecipeOutput());
    }

    @Override
    public void getIngredients(legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredients ingredients) {
        java.util.List<java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack>> inputs = new java.util.ArrayList<>();
        for (legacyconnector.v1_12_2.net.minecraft.item.crafting.Ingredient i : recipe.getIngredients()) {
            java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack> stacks = new java.util.ArrayList<>();
            if (i != null) for (legacyconnector.v1_12_2.net.minecraft.item.ItemStack s : i.getMatchingStacks()) if (s != null && !s.isEmpty()) stacks.add(s);
            inputs.add(stacks);
        }
        ingredients.setInputLists(legacyconnector.v1_12_2.net.minecraft.item.ItemStack.class, inputs);
        ingredients.setOutput(legacyconnector.v1_12_2.net.minecraft.item.ItemStack.class, recipe.getRecipeOutput());
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation getRegistryName() {
        return recipe.getRegistryName();
    }
}
