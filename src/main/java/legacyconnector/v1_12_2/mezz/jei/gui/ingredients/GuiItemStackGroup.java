package legacyconnector.v1_12_2.mezz.jei.gui.ingredients;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/**
 * JEI 4's (1.12.2) item slots of a recipe layout. Plugins with their own recipe transfer handler build one to hold the inputs they match
 * against the open container ({@code StackHelper.getMatchingItems}); the item slots the bridge hands a category are one too.
 */
public class GuiItemStackGroup extends GuiIngredientGroup<ItemStack> implements legacyconnector.v1_12_2.mezz.jei.api.gui.IGuiItemStackGroup {
    private static final legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRenderer<ItemStack> RENDERER = new legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.ingredients.item.ItemStackRenderer();

    public GuiItemStackGroup(legacyconnector.v1_12_2.mezz.jei.api.recipe.IFocus<ItemStack> focus, int cycleOffset) {
        super(legacyconnector.v1_12_2.mezz.jei.api.ingredients.VanillaTypes.ITEM, focus, cycleOffset);
    }

    /** An item slot is an 18-pixel frame with the item one pixel inside. */
    @Override
    public void init(int slotIndex, boolean input, int xPosition, int yPosition) {
        init(slotIndex, input, RENDERER, xPosition, yPosition, 18, 18, 1, 1);
    }

    @Override
    public void set(int slotIndex, List<ItemStack> itemStacks) {
        super.set(slotIndex, itemStacks);
    }

    @Override
    public void set(int slotIndex, ItemStack itemStack) {
        super.set(slotIndex, itemStack);
    }
}
