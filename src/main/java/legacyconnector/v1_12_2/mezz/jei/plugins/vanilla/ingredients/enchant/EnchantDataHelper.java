package legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.ingredients.enchant;

import com.google.common.base.MoreObjects;
import legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientHelper;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.IFocus;
import legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentData;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/** JEI 4's (1.12.2) helper for enchantments, which stand for their enchanted book. */
public class EnchantDataHelper implements IIngredientHelper<EnchantmentData> {
    private final EnchantedBookCache cache;
    private final IIngredientHelper<ItemStack> itemStackHelper;

    public EnchantDataHelper(EnchantedBookCache cache, IIngredientHelper<ItemStack> itemStackHelper) {
        this.cache = cache;
        this.itemStackHelper = itemStackHelper;
    }

    private legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation name(EnchantmentData ingredient) {
        var name = ingredient.enchantment.getRegistryName();
        if (name == null) throw new IllegalStateException("enchantment.getRegistryName() returned null for: " + getErrorInfo(ingredient));
        return name;
    }

    @Override
    public EnchantmentData getMatch(Iterable<EnchantmentData> ingredients, EnchantmentData toMatch) {
        for (var data : ingredients) {
            if (data.enchantmentLevel == toMatch.enchantmentLevel
                    && java.util.Objects.equals(data.enchantment.getRegistryName(), toMatch.enchantment.getRegistryName())) return data;
        }
        return null;
    }

    /** Looking up an enchantment looks up its book. */
    @Override
    public IFocus<?> translateFocus(IFocus<EnchantmentData> focus, IFocusFactory focusFactory) {
        return focusFactory.createFocus(focus.getMode(), cache.getEnchantedBook(focus.getValue()));
    }

    @Override
    public String getDisplayName(EnchantmentData ingredient) {
        return ingredient.enchantment.getTranslatedName(ingredient.enchantmentLevel);
    }

    @Override
    public String getUniqueId(EnchantmentData ingredient) {
        return "enchantment:" + ingredient.enchantment.getName() + ".lvl" + ingredient.enchantmentLevel;
    }

    @Override
    public String getModId(EnchantmentData ingredient) {
        return name(ingredient).getResourceDomain();
    }

    @Override
    public String getDisplayModId(EnchantmentData ingredient) {
        return itemStackHelper.getDisplayModId(cache.getEnchantedBook(ingredient));
    }

    @Override
    public String getResourceId(EnchantmentData ingredient) {
        return name(ingredient).getResourcePath();
    }

    @Override
    public ItemStack getCheatItemStack(EnchantmentData ingredient) {
        return cache.getEnchantedBook(ingredient);
    }

    @Override
    public EnchantmentData copyIngredient(EnchantmentData ingredient) {
        return new EnchantmentData(ingredient.enchantment, ingredient.enchantmentLevel);
    }

    @Override
    public boolean isIngredientOnServer(EnchantmentData ingredient) {
        return itemStackHelper.isIngredientOnServer(cache.getEnchantedBook(ingredient));
    }

    @Override
    public String getErrorInfo(EnchantmentData ingredient) {
        if (ingredient == null) return "null";
        return MoreObjects.toStringHelper(EnchantmentData.class).add("Enchantment", ingredient.enchantment.getName()).add("Level", ingredient.enchantmentLevel).toString();
    }
}
