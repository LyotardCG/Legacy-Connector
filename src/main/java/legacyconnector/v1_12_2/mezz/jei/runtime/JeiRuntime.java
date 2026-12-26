package legacyconnector.v1_12_2.mezz.jei.runtime;

/** JEI 4's (1.12.2) runtime, with the classes behind the API that mods ask for by name. The bridge makes one each time the modern JEI has started. */
public class JeiRuntime implements legacyconnector.v1_12_2.mezz.jei.api.IJeiRuntime {
    private final legacyconnector.v1_12_2.mezz.jei.recipes.RecipeRegistry recipeRegistry;
    private final legacyconnector.v1_12_2.mezz.jei.gui.overlay.IngredientListOverlay ingredientListOverlay;
    private final legacyconnector.v1_12_2.mezz.jei.api.IBookmarkOverlay bookmarkOverlay;
    private final legacyconnector.v1_12_2.mezz.jei.gui.overlay.ItemListOverlay itemListOverlay;
    private final legacyconnector.v1_12_2.mezz.jei.gui.recipes.RecipesGui recipesGui;
    private final legacyconnector.v1_12_2.mezz.jei.ingredients.IngredientFilter ingredientFilter;

    public JeiRuntime(legacyconnector.v1_12_2.mezz.jei.recipes.RecipeRegistry recipeRegistry, legacyconnector.v1_12_2.mezz.jei.gui.overlay.IngredientListOverlay ingredientListOverlay,
            legacyconnector.v1_12_2.mezz.jei.api.IBookmarkOverlay bookmarkOverlay, legacyconnector.v1_12_2.mezz.jei.gui.recipes.RecipesGui recipesGui, legacyconnector.v1_12_2.mezz.jei.ingredients.IngredientFilter ingredientFilter) {
        this.recipeRegistry = recipeRegistry;
        this.ingredientListOverlay = ingredientListOverlay;
        this.bookmarkOverlay = bookmarkOverlay;
        this.recipesGui = recipesGui;
        this.ingredientFilter = ingredientFilter;
        this.itemListOverlay = new legacyconnector.v1_12_2.mezz.jei.gui.overlay.ItemListOverlay(ingredientListOverlay, ingredientFilter);
    }

    @Override
    public legacyconnector.v1_12_2.mezz.jei.recipes.RecipeRegistry getRecipeRegistry() {
        return recipeRegistry;
    }

    @Override
    public legacyconnector.v1_12_2.mezz.jei.gui.overlay.ItemListOverlay getItemListOverlay() {
        return itemListOverlay;
    }

    @Override
    public legacyconnector.v1_12_2.mezz.jei.ingredients.IngredientFilter getIngredientFilter() {
        return ingredientFilter;
    }

    /** The overlay, brought up to date with the modern JEI's first: mods read the search field's place from its fields. */
    @Override
    public legacyconnector.v1_12_2.mezz.jei.gui.overlay.IngredientListOverlay getIngredientListOverlay() {
        ingredientListOverlay.mcc$update();
        return ingredientListOverlay;
    }

    @Override
    public legacyconnector.v1_12_2.mezz.jei.api.IBookmarkOverlay getBookmarkOverlay() {
        return bookmarkOverlay;
    }

    @Override
    public legacyconnector.v1_12_2.mezz.jei.gui.recipes.RecipesGui getRecipesGui() {
        return recipesGui;
    }
}
