package legacyconnector.v1_12_2.mezz.jei.plugins.vanilla;

/** JEI 2's (Minecraft 1.8.9) base of its own recipe wrappers, which mods extend and call back into: it draws nothing. */
public abstract class VanillaRecipeWrapper extends legacyconnector.v1_12_2.mezz.jei.api.recipe.BlankRecipeWrapper {
    @Override
    public void drawInfo(legacyconnector.v1_12_2.net.minecraft.client.Minecraft minecraft, int recipeWidth, int recipeHeight) {
    }

    @Override
    public void drawInfo(legacyconnector.v1_12_2.net.minecraft.client.Minecraft minecraft, int recipeWidth, int recipeHeight, int mouseX, int mouseY) {
    }

    @Override
    public void drawAnimations(legacyconnector.v1_12_2.net.minecraft.client.Minecraft minecraft, int recipeWidth, int recipeHeight) {
    }
}
