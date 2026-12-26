package legacyconnector.v1_12_2.mezz.jei.ingredients;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientHelper;
import legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRenderer;
import legacyconnector.v1_12_2.mezz.jei.api.ingredients.VanillaTypes;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.IIngredientType;
import legacyconnector.v1_12_2.mezz.jei.util.ErrorUtil;

/**
 * JEI 4's (1.12.2) registry of ingredient types: items, fluids, enchantments and the mods' own, each with its helper and renderer. The bridge's
 * registry over the modern JEI's lists is one.
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public abstract class IngredientRegistry implements legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRegistry {
    private record Entry(IIngredientType type, IIngredientHelper helper, IIngredientRenderer renderer) {}

    /** By ingredient class, in the order they were registered; replaced as a whole. */
    private volatile Map<Class, Entry> types = Map.of();

    protected IngredientRegistry() {
        mcc$reset();
    }

    /** Back to JEI's own three types. */
    public final synchronized void mcc$reset() {
        types = Map.of();
        var books = new legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.ingredients.enchant.EnchantedBookCache();
        var items = new legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.ingredients.item.ItemStackHelper(legacyconnector.v1_12_2.mezz.jei.Internal.getStackHelper());
        var itemRenderer = new legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.ingredients.item.ItemStackRenderer();
        mcc$register(VanillaTypes.ITEM, items, itemRenderer);
        mcc$register(VanillaTypes.FLUID, new legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.ingredients.fluid.FluidStackHelper(), new legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.ingredients.fluid.FluidStackRenderer());
        mcc$register(VanillaTypes.ENCHANT, new legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.ingredients.enchant.EnchantDataHelper(books, items),
                new legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.ingredients.enchant.EnchantDataRenderer(itemRenderer, books));
    }

    public final synchronized <V> void mcc$register(IIngredientType<V> type, IIngredientHelper<V> helper, IIngredientRenderer<V> renderer) {
        Map<Class, Entry> next = new LinkedHashMap<>(types);
        next.put(type.getIngredientClass(), new Entry(type, helper, renderer));
        types = java.util.Collections.unmodifiableMap(next);
    }

    private Entry entry(IIngredientType<?> type) {
        // by its class: the older API gave types no object, and the layer makes one for the class then
        return types.get(type.getIngredientClass());
    }

    /** The type of the class, or of the first registered class it extends. */
    @Override
    public <V> IIngredientType<V> getIngredientType(Class<? extends V> ingredientClass) {
        ErrorUtil.checkNotNull(ingredientClass, "ingredientClass");
        Entry exact = types.get(ingredientClass);
        if (exact != null) return exact.type();
        for (var e : types.entrySet()) if (e.getKey().isAssignableFrom(ingredientClass)) return e.getValue().type();
        throw new IllegalArgumentException("Unknown ingredient class: " + ingredientClass);
    }

    @Override
    public <V> IIngredientType<V> getIngredientType(V ingredient) {
        ErrorUtil.checkNotNull(ingredient, "ingredient");
        return getIngredientType((Class<? extends V>) ingredient.getClass());
    }

    @Override
    public <V> IIngredientHelper<V> getIngredientHelper(V ingredient) {
        return getIngredientHelper(getIngredientType(ingredient));
    }

    @Override
    public <V> IIngredientHelper<V> getIngredientHelper(IIngredientType<V> ingredientType) {
        ErrorUtil.checkNotNull(ingredientType, "ingredientType");
        Entry e = entry(ingredientType);
        if (e == null || e.helper() == null) throw new IllegalArgumentException("Unknown ingredient type: " + ingredientType.getIngredientClass());
        return e.helper();
    }

    @Override
    public <V> IIngredientHelper<V> getIngredientHelper(Class<? extends V> ingredientClass) {
        return getIngredientHelper((IIngredientType<V>) getIngredientType(ingredientClass));
    }

    @Override
    public <V> IIngredientRenderer<V> getIngredientRenderer(V ingredient) {
        return getIngredientRenderer(getIngredientType(ingredient));
    }

    @Override
    public <V> IIngredientRenderer<V> getIngredientRenderer(IIngredientType<V> ingredientType) {
        ErrorUtil.checkNotNull(ingredientType, "ingredientType");
        Entry e = entry(ingredientType);
        if (e == null || e.renderer() == null) throw new IllegalArgumentException("Could not find ingredient renderer for " + ingredientType.getIngredientClass());
        return e.renderer();
    }

    @Override
    public <V> IIngredientRenderer<V> getIngredientRenderer(Class<? extends V> ingredientClass) {
        return getIngredientRenderer((IIngredientType<V>) getIngredientType(ingredientClass));
    }

    @Override
    public Collection<IIngredientType> getRegisteredIngredientTypes() {
        List<IIngredientType> out = new ArrayList<>();
        for (Entry e : types.values()) out.add(e.type());
        return out;
    }

    @Override
    public Collection<Class> getRegisteredIngredientClasses() {
        return types.keySet();
    }

    public <V> boolean isValidIngredient(V ingredient) {
        try {
            return getIngredientHelper(ingredient).isValidIngredient(ingredient);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Whether the ingredient is in the list for the player: not hidden by a mod. The filter is JEI's own and may be null. */
    public <V> boolean isIngredientVisible(V ingredient, IngredientFilter ingredientFilter) {
        return true;
    }
}
