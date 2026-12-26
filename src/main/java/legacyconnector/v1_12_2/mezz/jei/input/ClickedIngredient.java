package legacyconnector.v1_12_2.mezz.jei.input;

import java.awt.Rectangle;
import legacyconnector.v1_12_2.mezz.jei.util.Log;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/** JEI 4's (1.12.2) ingredient at a mouse position, made only for ingredients that are valid. */
public class ClickedIngredient<V> implements IClickedIngredient<V> {
    private final V value;
    private final Rectangle area;
    private IOnClickHandler onClickHandler;
    private boolean allowsCheating;

    private ClickedIngredient(V value, Rectangle area) {
        this.value = value;
        this.area = area;
    }

    /** Null (with an error in the log) for an ingredient its helper calls invalid. */
    public static <V> ClickedIngredient<V> create(V value, Rectangle area) {
        legacyconnector.v1_12_2.mezz.jei.util.ErrorUtil.checkNotNull(value, "value");
        var helper = legacyconnector.v1_12_2.mezz.jei.Internal.getIngredientRegistry().getIngredientHelper(value);
        try {
            if (helper.isValidIngredient(value)) return new ClickedIngredient<>(value, area);
            Log.get().error("Clicked invalid ingredient. Ingredient Info: {}", helper.getErrorInfo(value));
        } catch (RuntimeException e) {
            Log.get().error("Clicked invalid ingredient. Ingredient Info: {}", helper.getErrorInfo(value), e);
        }
        return null;
    }

    @Override
    public V getValue() {
        return value;
    }

    @Override
    public Rectangle getArea() {
        return area;
    }

    public void setAllowsCheating() {
        allowsCheating = true;
    }

    @Override
    public void setOnClickHandler(IOnClickHandler onClickHandler) {
        this.onClickHandler = onClickHandler;
    }

    /** The stack cheat mode gives for it; empty where cheating is not offered. */
    @Override
    public ItemStack getCheatItemStack() {
        return allowsCheating ? legacyconnector.v1_12_2.mezz.jei.Internal.getIngredientRegistry().getIngredientHelper(value).getCheatItemStack(value) : ItemStack.EMPTY;
    }

    @Override
    public void onClickHandled() {
        if (onClickHandler != null) onClickHandler.onClick();
    }
}
