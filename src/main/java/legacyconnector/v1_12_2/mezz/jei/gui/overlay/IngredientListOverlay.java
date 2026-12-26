package legacyconnector.v1_12_2.mezz.jei.gui.overlay;

import com.google.common.collect.ImmutableList;
import org.kylebeep.legacyconnector.compat.jei.Jei1122Overlay;

/** JEI 4's (1.12.2) ingredient list beside the screen; plugins cast the runtime's overlay to it. It is the modern JEI's list seen from there. */
public class IngredientListOverlay implements legacyconnector.v1_12_2.mezz.jei.api.IIngredientListOverlay, legacyconnector.v1_12_2.mezz.jei.input.IShowsRecipeFocuses {
    private final legacyconnector.v1_12_2.mezz.jei.ingredients.IngredientFilter ingredientFilter;
    /** Plugins read this one by reflection, for its place, text and focus. */
    private final legacyconnector.v1_12_2.mezz.jei.input.GuiTextFieldFilter searchField;
    private final legacyconnector.v1_12_2.mezz.jei.gui.ghost.GhostIngredientDragManager ghostIngredientDragManager = new legacyconnector.v1_12_2.mezz.jei.gui.ghost.GhostIngredientDragManager();

    public IngredientListOverlay(legacyconnector.v1_12_2.mezz.jei.ingredients.IngredientFilter ingredientFilter) {
        this.ingredientFilter = ingredientFilter;
        this.searchField = new legacyconnector.v1_12_2.mezz.jei.input.GuiTextFieldFilter(0, ingredientFilter);
    }

    /** Takes over where the modern search field is and what the mouse is over. */
    public void mcc$update() {
        searchField.mcc$sync();
        // the modern JEI does not say when the mouse has left an ingredient a screen would take
        if (ghostIngredientDragManager.mcc$hovered() != null && Jei1122Overlay.listUnderMouse() == null) ghostIngredientDragManager.mcc$hover(null);
    }

    public legacyconnector.v1_12_2.mezz.jei.gui.ghost.GhostIngredientDragManager mcc$ghosts() {
        return ghostIngredientDragManager;
    }

    public void rebuildItemFilter() {
        ingredientFilter.invalidateCache();
    }

    @Override
    public boolean isListDisplayed() {
        return Jei1122Overlay.listDisplayed();
    }

    @Override
    public legacyconnector.v1_12_2.mezz.jei.input.IClickedIngredient<?> getIngredientUnderMouse(int mouseX, int mouseY) {
        if (!isListDisplayed()) return null;
        var clicked = Jei1122Overlay.listUnderMouse(mouseX, mouseY);
        if (clicked != null) clicked.setOnClickHandler(() -> setKeyboardFocus(false));
        return clicked;
    }

    @Override
    public Object getIngredientUnderMouse() {
        return isListDisplayed() ? Jei1122Overlay.listUnderMouse() : null;
    }

    @Override
    public boolean canSetFocusWithMouse() {
        return isListDisplayed();
    }

    /** Whether the search field has the keyboard. */
    @Override
    public boolean hasKeyboardFocus() {
        return isListDisplayed() && searchField.isFocused();
    }

    public void setKeyboardFocus(boolean keyboardFocus) {
        searchField.setFocused(keyboardFocus);
    }

    /** Puts a text a mod searched for into the search field. */
    public void onSetFilterText(String filterText) {
        searchField.setText(filterText);
    }

    /** What the page of the list shows. */
    @Override
    public ImmutableList<Object> getVisibleIngredients() {
        return isListDisplayed() ? Jei1122Overlay.visible() : ImmutableList.of();
    }
}
