package legacyconnector.v1_6_4.facade.forestry.api.recipes;

import java.util.HashMap;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.kylebeep.legacyconnector.v1_6_4.bridge.OwnLegacyMethods;

/**
 * Facade of the bridged Forestry API's {@code ICentrifugeManager} for 1.4.7 to 1.6.4 mods: the chances were whole percents ({@code 100}: always),
 * the 1.7.10 manager takes fractions of 1. See {@code Hierarchy.facadeOf}. Never instantiated.
 */
public final class ICentrifugeManager {
    private ICentrifugeManager() {}

    /** One product, always. */
    public static void addRecipe(legacyconnector.v1_7_10.forestry.api.recipes.ICentrifugeManager self, int timePerItem, ItemStack resource, ItemStack product) {
        java.lang.reflect.Method own = OwnLegacyMethods.find(self, "addRecipe", int.class, ItemStack.class, ItemStack.class);
        if (own != null) {
            OwnLegacyMethods.invoke(own, self, timePerItem, resource, product);
            return;
        }
        addRecipe(self, timePerItem, resource, new ItemStack[] {product}, new int[] {100});
    }

    /** Products with their chances, in order; more products than chances throws as it did. */
    public static void addRecipe(legacyconnector.v1_7_10.forestry.api.recipes.ICentrifugeManager self, int timePerItem, ItemStack resource, ItemStack[] produce, int[] chances) {
        java.lang.reflect.Method own = OwnLegacyMethods.find(self, "addRecipe", int.class, ItemStack.class, ItemStack[].class, int[].class);
        if (own != null) {
            OwnLegacyMethods.invoke(own, self, timePerItem, resource, produce, chances);
            return;
        }
        HashMap<ItemStack, Float> products = new HashMap<>();
        for (int i = 0; i < produce.length; i++) products.put(produce[i], chances[i] / 100f);
        self.addRecipe(timePerItem, resource, products);
    }

    /** Products as a map of stack to percent ({@code Integer}). */
    @SuppressWarnings("rawtypes")
    public static void addRecipe(legacyconnector.v1_7_10.forestry.api.recipes.ICentrifugeManager self, int timePerItem, ItemStack resource, HashMap products) {
        java.lang.reflect.Method own = OwnLegacyMethods.find(self, "addRecipe", int.class, ItemStack.class, HashMap.class);
        if (own != null) {
            OwnLegacyMethods.invoke(own, self, timePerItem, resource, products);
            return;
        }
        HashMap<ItemStack, Float> fractions = new HashMap<>();
        for (Object o : products.entrySet()) {
            java.util.Map.Entry e = (java.util.Map.Entry) o;
            fractions.put((ItemStack) e.getKey(), ((Number) e.getValue()).floatValue() / 100f);
        }
        self.addRecipe(timePerItem, resource, fractions);
    }
}
