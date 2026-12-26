package legacyconnector.v1_12_2.mezz.jei.api.ingredients;

/** JEI 4 API: identifies an ingredient of a mod's own type. Legacy plugins run on the modern JEI through org.kylebeep.legacyconnector.compat.jei.Jei1122Bridge. */
public interface IIngredientHelper<V> {
    default java.util.List<V> expandSubtypes(java.util.List<V> ingredients) {
        return ingredients;
    }
    default V getMatchingIngredient(V contained, java.util.Collection<V> ingredients) {
        for (V v : ingredients) if (java.util.Objects.equals(getUniqueId(v), getUniqueId(contained))) return v;
        return null;
    }
    /** The one of the ingredients that is this one, or null. */
    default V getMatch(Iterable<V> ingredients, V ingredientToMatch) {
        String id = getUniqueId(ingredientToMatch);
        for (V v : ingredients) if (java.util.Objects.equals(getUniqueId(v), id)) return v;
        return null;
    }
    /** Another ingredient that is looked up in place of this one (a fluid for its block). */
    default legacyconnector.v1_12_2.mezz.jei.api.recipe.IFocus<?> translateFocus(legacyconnector.v1_12_2.mezz.jei.api.recipe.IFocus<V> focus, IFocusFactory focusFactory) {
        return focus;
    }
    interface IFocusFactory {
        <T> legacyconnector.v1_12_2.mezz.jei.api.recipe.IFocus<T> createFocus(legacyconnector.v1_12_2.mezz.jei.api.recipe.IFocus.Mode mode, T ingredient);
    }
    String getDisplayName(V ingredient);
    String getUniqueId(V ingredient);
    default String getWildcardId(V ingredient) {
        return getUniqueId(ingredient);
    }
    default String getModId(V ingredient) {
        return "unknown";
    }
    /** The mod shown for the ingredient. */
    default String getDisplayModId(V ingredient) {
        return getModId(ingredient);
    }
    default Iterable<java.awt.Color> getColors(V ingredient) {
        return java.util.Collections.emptyList();
    }
    /** The stack cheat mode gives for the ingredient; empty when there is none. */
    default legacyconnector.v1_12_2.net.minecraft.item.ItemStack getCheatItemStack(V ingredient) {
        return legacyconnector.v1_12_2.net.minecraft.item.ItemStack.EMPTY;
    }
    /** An older name: gives the ingredient itself (null when that is not possible). */
    @Deprecated
    default legacyconnector.v1_12_2.net.minecraft.item.ItemStack cheatIngredient(V ingredient, boolean fullStack) {
        return legacyconnector.v1_12_2.net.minecraft.item.ItemStack.EMPTY;
    }
    default String getResourceId(V ingredient) {
        return getUniqueId(ingredient);
    }
    default V copyIngredient(V ingredient) {
        return ingredient;
    }
    String getErrorInfo(V ingredient);
    default boolean isValidIngredient(V ingredient) {
        return ingredient != null;
    }
    default boolean isIngredientOnServer(V ingredient) {
        return true;
    }
    default java.util.Collection<String> getOreDictNames(V ingredient) {
        return java.util.Collections.emptyList();
    }
    default java.util.Collection<String> getCreativeTabNames(V ingredient) {
        return java.util.Collections.emptyList();
    }
    default java.awt.Color getColor(V ingredient) {
        return null;
    }
}
