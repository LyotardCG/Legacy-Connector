package legacyconnector.v1_12_2.mezz.jei.startup;

import java.util.ArrayList;
import java.util.List;

/** What JEI 4's (1.12.2) mod name helpers share. */
public abstract class AbstractModIdHelper implements IModIdHelper {
    @Override
    public <T> String getModNameForIngredient(T ingredient, legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientHelper<T> ingredientHelper) {
        return getModNameForModId(ingredientHelper.getModId(ingredient));
    }

    /** The tooltip with the formatted mod name below it, as a new list; the same list when tooltips show no mod name. */
    @Override
    public <T> List<String> addModNameToIngredientTooltip(List<String> tooltip, T ingredient, legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientHelper<T> ingredientHelper) {
        if (legacyconnector.v1_12_2.mezz.jei.config.Config.getModNameFormat().isEmpty()) return tooltip;
        String name = getFormattedModNameForModId(ingredientHelper.getDisplayModId(ingredient));
        if (name == null) return tooltip;
        List<String> out = new ArrayList<>(tooltip);
        out.add(name);
        return out;
    }
}
