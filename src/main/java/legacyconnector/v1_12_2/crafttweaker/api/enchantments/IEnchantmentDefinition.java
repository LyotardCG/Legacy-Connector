package legacyconnector.v1_12_2.crafttweaker.api.enchantments;

import legacyconnector.v1_12_2.crafttweaker.api.item.IItemStack;

public interface IEnchantmentDefinition {
    int getID();
    String getRegistryName();
    String getName();
    void setName(String name);
    boolean canApply(IItemStack stack);
    boolean canApplyAtEnchantmentTable(IItemStack stack);
    int getMaxLevel();
    int getMinLevel();
    int getMaxEnchantability(int level);
    int getMinEnchantability(int level);
    String getTranslatedName(int level);
    boolean isAllowedOnBooks();
    boolean isCompatibleWith(IEnchantmentDefinition other);
    boolean isCurse();
    boolean isTreasureEnchantment();
    IEnchantment makeEnchantment(int level);
    int compare(IEnchantmentDefinition other);
    /** The Forge {@code Enchantment}. */
    Object getInternal();
}
