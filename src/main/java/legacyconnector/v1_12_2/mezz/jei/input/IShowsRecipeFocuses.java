package legacyconnector.v1_12_2.mezz.jei.input;

/** JEI 4's (1.12.2) parts of the screen that show ingredients: the list, the bookmarks, the recipes. */
public interface IShowsRecipeFocuses {
    /** The ingredient there, or null. */
    IClickedIngredient<?> getIngredientUnderMouse(int mouseX, int mouseY);

    boolean canSetFocusWithMouse();
}
