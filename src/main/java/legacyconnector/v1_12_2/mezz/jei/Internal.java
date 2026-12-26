package legacyconnector.v1_12_2.mezz.jei;

/** JEI 4's (1.12.2) internal access point; plugins' own recipe transfer handlers take the stack helper from here. */
public final class Internal {
    private static final legacyconnector.v1_12_2.mezz.jei.startup.StackHelper STACK_HELPER = new legacyconnector.v1_12_2.mezz.jei.startup.StackHelper();
    /** JEI 4's input handler (plugins reach the bookmark list through it by reflection). */
    private static final legacyconnector.v1_12_2.mezz.jei.input.InputHandler inputHandler = new legacyconnector.v1_12_2.mezz.jei.input.InputHandler();
    private static volatile legacyconnector.v1_12_2.mezz.jei.runtime.JeiRuntime runtime;
    private static volatile legacyconnector.v1_12_2.mezz.jei.ingredients.IngredientRegistry ingredientRegistry;
    /** Plugins read this one by reflection, under this name. */
    private static volatile legacyconnector.v1_12_2.mezz.jei.ingredients.IngredientFilter ingredientFilter;

    private Internal() {
    }

    public static legacyconnector.v1_12_2.mezz.jei.input.InputHandler getInputHandler() {
        return inputHandler;
    }

    public static legacyconnector.v1_12_2.mezz.jei.startup.StackHelper getStackHelper() {
        return STACK_HELPER;
    }

    /** The running JEI, or null before it has started. */
    public static legacyconnector.v1_12_2.mezz.jei.runtime.JeiRuntime getRuntime() {
        return runtime;
    }

    public static void setRuntime(legacyconnector.v1_12_2.mezz.jei.runtime.JeiRuntime runtime) {
        Internal.runtime = runtime;
    }

    public static legacyconnector.v1_12_2.mezz.jei.ingredients.IngredientRegistry getIngredientRegistry() {
        var registry = ingredientRegistry;
        if (registry == null) throw new IllegalStateException("Ingredient Registry has not been created yet.");
        return registry;
    }

    public static void setIngredientRegistry(legacyconnector.v1_12_2.mezz.jei.ingredients.IngredientRegistry ingredientRegistry) {
        Internal.ingredientRegistry = ingredientRegistry;
    }

    /** The registry, or null before JEI has started (no exception). */
    public static legacyconnector.v1_12_2.mezz.jei.ingredients.IngredientRegistry mcc$ingredientRegistry() {
        return ingredientRegistry;
    }

    public static legacyconnector.v1_12_2.mezz.jei.ingredients.IngredientFilter getIngredientFilter() {
        var filter = ingredientFilter;
        if (filter == null) throw new IllegalStateException("Ingredient Filter has not been created yet.");
        return filter;
    }

    public static void setIngredientFilter(legacyconnector.v1_12_2.mezz.jei.ingredients.IngredientFilter ingredientFilter) {
        Internal.ingredientFilter = ingredientFilter;
    }
}
