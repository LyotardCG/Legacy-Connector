package legacyconnector.v1_12_2.mezz.jei.gui.overlay;

import com.google.common.collect.ImmutableList;
import legacyconnector.v1_12_2.mezz.jei.config.Config;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/** JEI 3's item list as JEI 4 (1.12.2) still answered it: the item stacks of the ingredient list. */
public class ItemListOverlay implements legacyconnector.v1_12_2.mezz.jei.api.IItemListOverlay {
    private final IngredientListOverlay ingredientListOverlay;
    private final legacyconnector.v1_12_2.mezz.jei.api.IIngredientFilter ingredientFilter;

    public ItemListOverlay(IngredientListOverlay ingredientListOverlay, legacyconnector.v1_12_2.mezz.jei.api.IIngredientFilter ingredientFilter) {
        this.ingredientListOverlay = ingredientListOverlay;
        this.ingredientFilter = ingredientFilter;
    }

    private static ImmutableList<ItemStack> items(ImmutableList<Object> ingredients) {
        var out = ImmutableList.<ItemStack>builder();
        for (Object o : ingredients) if (o instanceof ItemStack s) out.add(s);
        return out.build();
    }

    @Override
    public boolean hasKeyboardFocus() {
        return ingredientListOverlay.hasKeyboardFocus();
    }

    /** The item under the mouse, or null (also over a fluid). */
    @Override
    public ItemStack getStackUnderMouse() {
        return ingredientListOverlay.getIngredientUnderMouse() instanceof ItemStack s ? s : null;
    }

    @Override
    public void setFilterText(String filterText) {
        legacyconnector.v1_12_2.mezz.jei.util.ErrorUtil.checkNotNull(filterText, "filterText");
        if (Config.setFilterText(filterText)) ingredientListOverlay.onSetFilterText(filterText);
    }

    @Override
    public String getFilterText() {
        return Config.getFilterText();
    }

    @Override
    public ImmutableList<ItemStack> getFilteredStacks() {
        return items(ingredientFilter.getFilteredIngredients());
    }

    @Override
    public ImmutableList<ItemStack> getVisibleStacks() {
        return ingredientListOverlay.isListDisplayed() ? items(ingredientListOverlay.getVisibleIngredients()) : ImmutableList.of();
    }

    /** JEI 4 had dropped the highlighting; the call did nothing. */
    @Override
    public void highlightStacks(java.util.Collection<ItemStack> stacks) {
    }
}
