package legacyconnector.v1_12_2.mezz.jei.api.gui;

/** JEI 4 (Minecraft 1.12.2) API: lays out a 3x3 grid. Legacy plugins run on the modern JEI through org.kylepitcock.legacyconnector.compat.jei.Jei1122Bridge. */
public interface ICraftingGridHelper {
    void setInputs(IGuiItemStackGroup guiItemStacks, java.util.List<java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack>> input);
    void setInputs(IGuiItemStackGroup guiItemStacks, java.util.List<java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack>> input, int width, int height);
    /** JEI 4.12+: the same for any ingredient group of items. */
    default void setInputs(IGuiIngredientGroup<legacyconnector.v1_12_2.net.minecraft.item.ItemStack> guiIngredients, java.util.List<java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack>> input) {
        if (guiIngredients instanceof IGuiItemStackGroup g) setInputs(g, input);
    }
    default void setInputs(IGuiIngredientGroup<legacyconnector.v1_12_2.net.minecraft.item.ItemStack> guiIngredients, java.util.List<java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack>> input, int width, int height) {
        if (guiIngredients instanceof IGuiItemStackGroup g) setInputs(g, input, width, height);
    }
    /** JEI 4.0-4.2 (Minecraft 1.11.2) names: the inputs as {@link #setInputs}, the output into the helper's output slot. */
    default void setInputStacks(IGuiItemStackGroup guiItemStacks, java.util.List<java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack>> input) {
        setInputs(guiItemStacks, input);
    }
    default void setInputStacks(IGuiItemStackGroup guiItemStacks, java.util.List<java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack>> input, int width, int height) {
        setInputs(guiItemStacks, input, width, height);
    }
    default void setOutput(IGuiItemStackGroup guiItemStacks, java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack> output) {
        guiItemStacks.set(mcc$outputSlot(), output);
    }
    /** The output slot given to {@code IGuiHelper.createCraftingGridHelper}. */
    default int mcc$outputSlot() {
        return 0;
    }
}
