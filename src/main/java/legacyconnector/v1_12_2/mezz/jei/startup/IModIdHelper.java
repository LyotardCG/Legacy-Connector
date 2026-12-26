package legacyconnector.v1_12_2.mezz.jei.startup;

import java.util.List;

/** JEI 4's (1.12.2) mod names of ingredients. */
public interface IModIdHelper {
    String getModNameForModId(String modId);

    /** The name as tooltips show it, or null when they show none. */
    String getFormattedModNameForModId(String modId);

    <T> String getModNameForIngredient(T ingredient, legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientHelper<T> ingredientHelper);

    <T> List<String> addModNameToIngredientTooltip(List<String> tooltip, T ingredient, legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientHelper<T> ingredientHelper);

    String getModNameTooltipFormatting();
}
