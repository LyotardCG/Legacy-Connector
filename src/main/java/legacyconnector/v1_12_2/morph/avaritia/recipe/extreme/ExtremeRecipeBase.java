package legacyconnector.v1_12_2.morph.avaritia.recipe.extreme;

import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;

public abstract class ExtremeRecipeBase extends IForgeRegistryEntry.Impl<IExtremeRecipe> implements IExtremeRecipe {
    @Override
    public boolean canFit(int width, int height) {
        return width >= 9 && height >= 9;
    }
}
