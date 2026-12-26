package legacyconnector.v1_12_2.mezz.jei.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import legacyconnector.v1_12_2.mezz.jei.Internal;
import legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientHelper;
import legacyconnector.v1_12_2.mezz.jei.api.ingredients.VanillaTypes;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.IIngredientType;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.IRecipeHandler;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.IRecipeWrapper;
import legacyconnector.v1_12_2.mezz.jei.startup.IModIdHelper;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/** JEI 4's (1.12.2) argument checks and descriptions of broken recipes, which plugins use for their own. */
public final class ErrorUtil {
    private static IModIdHelper modIdHelper;

    private ErrorUtil() {}

    public static void setModIdHelper(IModIdHelper modIdHelper) {
        ErrorUtil.modIdHelper = modIdHelper;
    }

    /** The recipe, then what it makes and takes by its wrapper. */
    public static <T> String getInfoFromRecipe(T recipe, IRecipeWrapper recipeWrapper) {
        StringBuilder info = new StringBuilder(getNameForRecipe(recipe));
        var ingredients = new legacyconnector.v1_12_2.mezz.jei.ingredients.Ingredients();
        try {
            recipeWrapper.getIngredients(ingredients);
        } catch (RuntimeException | LinkageError ignored) {
            return info.append("\nFailed to get ingredients from recipe wrapper").toString();
        }
        info.append("\nOutputs:");
        for (IIngredientType<?> type : ingredients.getOutputIngredients().keySet()) line(info, type, infoOf(type, ingredients.getOutputs(type)));
        info.append("\nInputs:");
        for (IIngredientType<?> type : ingredients.getInputIngredients().keySet()) line(info, type, infoOf(type, ingredients.getInputs(type)));
        return info.toString();
    }

    private static void line(StringBuilder info, IIngredientType<?> type, List<String> slots) {
        info.append('\n').append(type.getIngredientClass().getName()).append(": ").append(slots);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static List<String> infoOf(IIngredientType type, List slots) {
        return getIngredientInfo(type, slots);
    }

    /** JEI 2 and 3 (Minecraft 1.8.9 to 1.10.2): the same for a recipe whose handler finds it broken. The handler makes the wrapper; the line for a handler that fails at that is the layer's wording. */
    public static <T> String getInfoFromBrokenRecipe(T recipe, IRecipeHandler<T> recipeHandler) {
        IRecipeWrapper wrapper;
        try {
            wrapper = recipeHandler.getRecipeWrapper(recipe);
        } catch (RuntimeException | LinkageError ignored) {
            return getNameForRecipe(recipe) + "\nFailed to create recipe wrapper";
        }
        return getInfoFromRecipe(recipe, wrapper);
    }

    public static String getNameForRecipe(Object recipe) {
        if (recipe instanceof legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry<?> entry && entry.getRegistryName() != null) {
            var name = entry.getRegistryName();
            String id = name + " " + recipe.getClass();
            return modIdHelper == null ? id : modIdHelper.getModNameForModId(name.getResourceDomain()) + " " + id;
        }
        try {
            return recipe.toString();
        } catch (RuntimeException e) {
            Log.get().error("Failed recipe.toString", e);
            return recipe.getClass().toString();
        }
    }

    /** The same for a crafting recipe without a wrapper: its entries (stacks, ore names, lists) and its result. */
    @SuppressWarnings("rawtypes")
    public static <T> String getInfoFromBrokenCraftingRecipe(T recipe, List inputs, ItemStack output) {
        StringBuilder info = new StringBuilder(getNameForRecipe(recipe));
        info.append("\nOutputs:");
        line(info, VanillaTypes.ITEM, getIngredientInfo(VanillaTypes.ITEM, Collections.singletonList(Collections.singletonList(output))));
        info.append("\nInputs:");
        line(info, VanillaTypes.ITEM, getIngredientInfo(VanillaTypes.ITEM, Internal.getStackHelper().expandRecipeItemStackInputs(inputs, false)));
        return info.toString();
    }

    public static <T> String getIngredientInfo(T ingredient) {
        return Internal.getIngredientRegistry().getIngredientHelper(ingredient).getErrorInfo(ingredient);
    }

    /** One text for each slot. */
    public static <T> List<String> getIngredientInfo(IIngredientType<T> ingredientType, List<? extends List<T>> ingredients) {
        IIngredientHelper<T> helper = Internal.getIngredientRegistry().getIngredientHelper(ingredientType);
        List<String> out = new ArrayList<>(ingredients.size());
        for (List<T> slot : ingredients) {
            List<String> infos = new ArrayList<>(slot.size());
            for (T ingredient : slot) infos.add(helper.getErrorInfo(ingredient));
            out.add(infos.toString());
        }
        return out;
    }

    public static String getItemStackInfo(ItemStack itemStack) {
        if (itemStack == null) return "null";
        var item = itemStack.getItem();
        String itemName;
        if (item.getRegistryName() != null) {
            itemName = item.getRegistryName().toString();
        } else if (item instanceof legacyconnector.v1_12_2.net.minecraft.item.ItemBlock itemBlock) {
            var block = itemBlock.getBlock();
            itemName = "ItemBlock(" + (block == null ? "null" : block.getRegistryName() != null ? block.getRegistryName().toString() : block.getClass().getName()) + ")";
        } else {
            itemName = item.getClass().getName();
        }
        var nbt = itemStack.getTagCompound();
        return itemStack + " " + itemName + (nbt == null ? "" : " nbt:" + nbt);
    }

    public static void checkNotEmpty(String string, String name) {
        checkNotNull(string, name);
        if (string.isEmpty()) throw new IllegalArgumentException(name + " must not be empty.");
    }

    public static void checkNotEmpty(ItemStack itemStack) {
        checkNotNull(itemStack, "ItemStack");
        if (itemStack.isEmpty()) throw new IllegalArgumentException("ItemStack value must not be empty. " + getItemStackInfo(itemStack));
    }

    public static void checkNotEmpty(ItemStack itemStack, String name) {
        checkNotNull(itemStack, name);
        if (itemStack.isEmpty()) throw new IllegalArgumentException("ItemStack " + name + " must not be empty. " + getItemStackInfo(itemStack));
    }

    public static <T> void checkNotEmpty(T[] values, String name) {
        checkNotNull(values, name);
        if (values.length == 0) throw new IllegalArgumentException(name + " must not be empty.");
        for (T value : values) if (value == null) throw new NullPointerException(name + " must not contain null values.");
    }

    @SuppressWarnings("rawtypes")
    public static void checkNotEmpty(Collection values, String name) {
        checkNotNull(values, name);
        if (values.isEmpty()) throw new IllegalArgumentException(name + " must not be empty.");
        if (values instanceof legacyconnector.v1_12_2.net.minecraft.util.NonNullList) return;
        for (Object value : values) if (value == null) throw new NullPointerException(name + " must not contain null values.");
    }

    public static <T> T checkNotNull(T object, String name) {
        if (object == null) throw new NullPointerException(name + " must not be null.");
        return object;
    }

    public static <T> void checkIsValidIngredient(T ingredient, String name) {
        checkNotNull(ingredient, name);
        IIngredientHelper<T> helper = Internal.getIngredientRegistry().getIngredientHelper(ingredient);
        if (!helper.isValidIngredient(ingredient)) {
            throw new IllegalArgumentException("Invalid ingredient found. Parameter Name: " + name + " Ingredient Info: " + helper.getErrorInfo(ingredient));
        }
    }

    public static void assertMainThread() {
        var minecraft = net.minecraft.client.Minecraft.getInstance();
        if (minecraft == null || minecraft.isSameThread()) return;
        throw new IllegalStateException("A JEI API method is being called by another mod from the wrong thread:\n" + Thread.currentThread()
                + "\nIt must be called on the main thread by using Minecraft.addScheduledTask.");
    }

    /** Throws the crash report of an ingredient whose drawing failed (the return type only lets callers write {@code throw}). */
    public static <T> legacyconnector.v1_12_2.net.minecraft.util.ReportedException createRenderIngredientException(Throwable throwable, T ingredient) {
        var registry = Internal.getIngredientRegistry();
        IIngredientType<T> type = registry.getIngredientType(ingredient);
        IIngredientHelper<T> helper = registry.getIngredientHelper(type);
        var report = legacyconnector.v1_12_2.net.minecraft.crash.CrashReport.makeCrashReport(throwable, "Rendering ingredient");
        var shown = report.makeCategory("Ingredient being rendered");
        if (modIdHelper != null) shown.addDetail("Mod Name", () -> modIdHelper.getModNameForModId(helper.getDisplayModId(ingredient)));
        shown.addDetail("Registry Name", () -> helper.getModId(ingredient) + ":" + helper.getResourceId(ingredient));
        shown.addDetail("Display Name", () -> helper.getDisplayName(ingredient));
        shown.addDetail("String Name", ingredient::toString);
        var jei = report.makeCategory("JEI render details");
        jei.addDetail("Unique Id (for Blacklist)", () -> helper.getUniqueId(ingredient));
        jei.addDetail("Ingredient Type", () -> type.getIngredientClass().toString());
        jei.addDetail("Error Info", () -> helper.getErrorInfo(ingredient));
        jei.addDetail("Filter Text", legacyconnector.v1_12_2.mezz.jei.config.Config::getFilterText);
        jei.addDetail("Edit Mode Enabled", () -> Boolean.toString(legacyconnector.v1_12_2.mezz.jei.config.Config.isEditModeEnabled()));
        jei.addDetail("Debug Mode Enabled", () -> Boolean.toString(legacyconnector.v1_12_2.mezz.jei.config.Config.isDebugModeEnabled()));
        throw new legacyconnector.v1_12_2.net.minecraft.util.ReportedException(report);
    }
}
