package legacyconnector.v1_12_2.mezz.jei.api.ingredients;

/** JEI 4 (Minecraft 1.12.2) API: every ingredient of the game. Legacy plugins run on the modern JEI through org.kylebeep.legacyconnector.compat.jei.Jei1122Bridge. */
public interface IIngredientRegistry {
    <V> java.util.Collection<V> getAllIngredients(legacyconnector.v1_12_2.mezz.jei.api.recipe.IIngredientType<V> ingredientType);
    <V> java.util.Collection<V> getAllIngredients(Class<V> ingredientClass);
    /** JEI 3 name of getAllIngredients. */
    @Deprecated
    default <V> java.util.List<V> getIngredients(Class<V> ingredientClass) {
        return new java.util.ArrayList<>(getAllIngredients(ingredientClass));
    }
    java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack> getFuels();
    java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack> getPotionIngredients();
    boolean isFuel(legacyconnector.v1_12_2.net.minecraft.item.ItemStack itemStack);
    <V> void addIngredientsAtRuntime(Class<V> ingredientClass, java.util.List<V> ingredients);
    @SuppressWarnings("unchecked")
    default <V> void addIngredientsAtRuntime(legacyconnector.v1_12_2.mezz.jei.api.recipe.IIngredientType<V> type, java.util.Collection<V> ingredients) {
        if (type != null && ingredients != null) addIngredientsAtRuntime((Class<V>) type.getIngredientClass(), (java.util.List<V>) new java.util.ArrayList<V>(ingredients));
    }
    /** Takes ingredients out of the list while the game runs (stage mods hide locked items). */
    <V> void removeIngredientsAtRuntime(Class<V> ingredientClass, java.util.List<V> ingredients);
    @SuppressWarnings("unchecked")
    default <V> void removeIngredientsAtRuntime(legacyconnector.v1_12_2.mezz.jei.api.recipe.IIngredientType<V> type, java.util.Collection<V> ingredients) {
        if (type != null && ingredients != null) removeIngredientsAtRuntime((Class<V>) type.getIngredientClass(), (java.util.List<V>) new java.util.ArrayList<V>(ingredients));
    }
    /** JEI 4 also took any collection. */
    default <V> void addIngredientsAtRuntime(Class<V> ingredientClass, java.util.Collection<V> ingredients) {
        if (ingredients != null) addIngredientsAtRuntime(ingredientClass, (java.util.List<V>) new java.util.ArrayList<V>(ingredients));
    }
    default <V> void removeIngredientsAtRuntime(Class<V> ingredientClass, java.util.Collection<V> ingredients) {
        if (ingredients != null) removeIngredientsAtRuntime(ingredientClass, (java.util.List<V>) new java.util.ArrayList<V>(ingredients));
    }
    /** The helper of the ingredient's type; an {@code IllegalArgumentException} for a type nobody registered. */
    <V> legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientHelper<V> getIngredientHelper(V ingredient);
    <V> legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientHelper<V> getIngredientHelper(legacyconnector.v1_12_2.mezz.jei.api.recipe.IIngredientType<V> ingredientType);
    <V> legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientHelper<V> getIngredientHelper(Class<? extends V> ingredientClass);
    <V> legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRenderer<V> getIngredientRenderer(V ingredient);
    <V> legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRenderer<V> getIngredientRenderer(legacyconnector.v1_12_2.mezz.jei.api.recipe.IIngredientType<V> ingredientType);
    <V> legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRenderer<V> getIngredientRenderer(Class<? extends V> ingredientClass);
    <V> legacyconnector.v1_12_2.mezz.jei.api.recipe.IIngredientType<V> getIngredientType(V ingredient);
    <V> legacyconnector.v1_12_2.mezz.jei.api.recipe.IIngredientType<V> getIngredientType(Class<? extends V> ingredientClass);
    @SuppressWarnings("rawtypes")
    java.util.Collection<legacyconnector.v1_12_2.mezz.jei.api.recipe.IIngredientType> getRegisteredIngredientTypes();
    @SuppressWarnings("rawtypes")
    java.util.Collection<Class> getRegisteredIngredientClasses();
}
