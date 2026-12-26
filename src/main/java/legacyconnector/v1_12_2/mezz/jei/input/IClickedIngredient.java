package legacyconnector.v1_12_2.mezz.jei.input;

/** JEI 4's (1.12.2) ingredient at a mouse position. */
public interface IClickedIngredient<V> {
    V getValue();

    /** Where it is drawn, or null when that is not known. */
    java.awt.Rectangle getArea();

    legacyconnector.v1_12_2.net.minecraft.item.ItemStack getCheatItemStack();

    void onClickHandled();

    void setOnClickHandler(IOnClickHandler onClickHandler);

    @FunctionalInterface
    interface IOnClickHandler {
        void onClick();
    }
}
