package legacyconnector.v1_12_2.crafttweaker.mc1120.enchantments;

import legacyconnector.v1_12_2.crafttweaker.api.enchantments.IEnchantment;
import legacyconnector.v1_12_2.crafttweaker.api.enchantments.IEnchantmentDefinition;
import legacyconnector.v1_12_2.crafttweaker.api.item.IItemStack;
import legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

public class MCEnchantmentDefinition implements IEnchantmentDefinition {
    public final Enchantment enchantment;

    public MCEnchantmentDefinition(Enchantment enchantment) {
        this.enchantment = enchantment;
    }

    public MCEnchantmentDefinition(int id) {
        this(Enchantment.getEnchantmentByID(id));
    }

    @Override public int getID() { return Enchantment.getEnchantmentID(enchantment); }
    @Override public String getRegistryName() {
        var name = enchantment.getRegistryName();
        return name == null ? null : name.toString();
    }
    @Override public String getName() { return enchantment.getName(); }
    @Override public void setName(String name) { enchantment.setName(name); }
    @Override public boolean canApply(IItemStack stack) { return enchantment.canApply((ItemStack) stack.getInternal()); }
    @Override public boolean canApplyAtEnchantmentTable(IItemStack stack) {
        return enchantment.canApplyAtEnchantingTable((ItemStack) stack.getInternal());
    }
    @Override public int getMaxLevel() { return enchantment.getMaxLevel(); }
    @Override public int getMinLevel() { return enchantment.getMinLevel(); }
    @Override public int getMaxEnchantability(int level) { return enchantment.getMaxEnchantability(level); }
    @Override public int getMinEnchantability(int level) { return enchantment.getMinEnchantability(level); }
    @Override public String getTranslatedName(int level) { return enchantment.getTranslatedName(level); }
    @Override public boolean isAllowedOnBooks() { return enchantment.isAllowedOnBooks(); }
    @Override public boolean isCompatibleWith(IEnchantmentDefinition other) {
        return enchantment.isCompatibleWith((Enchantment) other.getInternal());
    }
    @Override public boolean isCurse() { return enchantment.isCurse(); }
    @Override public boolean isTreasureEnchantment() { return enchantment.isTreasureEnchantment(); }
    @Override public IEnchantment makeEnchantment(int level) { return new MCEnchantment(enchantment, level); }
    @Override public int compare(IEnchantmentDefinition other) { return Integer.compare(getID(), other.getID()); }
    @Override public Object getInternal() { return enchantment; }
}
