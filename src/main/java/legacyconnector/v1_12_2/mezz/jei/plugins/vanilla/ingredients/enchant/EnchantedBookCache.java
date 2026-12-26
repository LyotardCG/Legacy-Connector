package legacyconnector.v1_12_2.mezz.jei.plugins.vanilla.ingredients.enchant;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentData;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/** JEI 4's (1.12.2) enchanted books, one for each enchantment and level. */
public class EnchantedBookCache {
    private final Map<String, ItemStack> cache = new HashMap<>();

    public synchronized ItemStack getEnchantedBook(EnchantmentData enchantmentData) {
        var name = enchantmentData.enchantment.getRegistryName();
        if (name == null) throw new IllegalArgumentException("Enchantment has no registry name: " + enchantmentData.enchantment.getName());
        return cache.computeIfAbsent(name + "#" + enchantmentData.enchantmentLevel,
                k -> legacyconnector.v1_12_2.net.minecraft.item.ItemEnchantedBook.getEnchantedItemStack(enchantmentData));
    }
}
