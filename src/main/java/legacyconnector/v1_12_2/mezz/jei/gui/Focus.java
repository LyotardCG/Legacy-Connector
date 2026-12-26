package legacyconnector.v1_12_2.mezz.jei.gui;

import legacyconnector.v1_12_2.mezz.jei.api.recipe.IFocus;
import legacyconnector.v1_12_2.mezz.jei.util.ErrorUtil;

/** JEI 4's (1.12.2) focus: a copy of the ingredient that is looked up and whether as input or output; both are checked when it is made. */
public class Focus<V> implements IFocus<V> {
    private final IFocus.Mode mode;
    private final V value;

    public Focus(IFocus.Mode mode, V value) {
        this.mode = mode;
        // the helper is asked first, so a missing value fails there, as in JEI 4
        this.value = legacyconnector.v1_12_2.mezz.jei.Internal.getIngredientRegistry().getIngredientHelper(value).copyIngredient(value);
        checkInternal(this);
    }

    /** The focus itself when it is JEI's, a checked copy of a mod's own one. */
    public static <V> Focus<V> check(IFocus<V> focus) {
        ErrorUtil.checkNotNull(focus, "focus");
        if (focus instanceof Focus<V> own) {
            checkInternal(own);
            return own;
        }
        return new Focus<>(focus.getMode(), focus.getValue());
    }

    private static void checkInternal(IFocus<?> focus) {
        ErrorUtil.checkNotNull(focus.getMode(), "focus mode");
        ErrorUtil.checkIsValidIngredient(focus.getValue(), "focus value");
    }

    @Override
    public V getValue() {
        return value;
    }

    @Override
    public IFocus.Mode getMode() {
        return mode;
    }
}
