package legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.anvil;

import java.util.Collections;
import java.util.List;
import legacyconnector.v1_12_2.mezz.jei.api.ingredients.VanillaTypes;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/** JEI 4's (1.12.2) anvil recipe: shown as a modern anvil recipe when it is added to JEI's anvil category. */
public class AnvilRecipeWrapper implements legacyconnector.v1_12_2.mezz.jei.api.recipe.IRecipeWrapper {
    private final List<List<ItemStack>> inputs;
    private final List<List<ItemStack>> output;

    public AnvilRecipeWrapper(List<ItemStack> leftInput, List<ItemStack> rightInputs, List<ItemStack> outputs) {
        this.inputs = List.of(leftInput, rightInputs);
        this.output = Collections.singletonList(outputs);
    }

    /**
     * JEI 4 drew the level cost here, and only in its own anvil category (that filled the data the cost was computed from; without it the
     * method returned). The modern anvil category draws the cost itself, so nothing is left to draw.
     */
    @Override
    public void drawInfo(legacyconnector.v1_12_2.net.minecraft.client.Minecraft minecraft, int recipeWidth, int recipeHeight, int mouseX, int mouseY) {
    }

    @Override
    public void getIngredients(legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredients ingredients) {
        ingredients.setInputLists(VanillaTypes.ITEM, inputs);
        ingredients.setOutputLists(VanillaTypes.ITEM, output);
    }

    public List<ItemStack> mcc$left() {
        return inputs.get(0);
    }

    public List<ItemStack> mcc$right() {
        return inputs.get(1);
    }

    public List<ItemStack> mcc$outputs() {
        return output.get(0);
    }
}
