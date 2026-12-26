package legacyconnector.v1_12_2.mezz.jei.gui.ingredients;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/** JEI 4's (1.12.2) entry of the ingredient list with the texts it is found by. */
public interface IIngredientListElement<V> {
    V getIngredient();

    int getOrderIndex();

    legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientHelper<V> getIngredientHelper();

    legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRenderer<V> getIngredientRenderer();

    String getDisplayName();

    String getModNameForSorting();

    Set<String> getModNameStrings();

    List<String> getTooltipStrings();

    Collection<String> getOreDictStrings();

    Collection<String> getCreativeTabsStrings();

    Collection<String> getColorStrings();

    String getResourceId();

    boolean isVisible();

    void setVisible(boolean visible);
}
