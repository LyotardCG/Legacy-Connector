package legacyconnector.v1_12_2.crafttweaker.api.enchantments;

import legacyconnector.v1_12_2.crafttweaker.api.item.IItemStack;

/** An enchantment of a level. The original's script data members (makeTag, makeBookTag, makeTagInternal) are not in the shim. */
public interface IEnchantment {
    IEnchantmentDefinition getDefinition();
    IItemStack makeBook();
    int getLevel();
    void setLevel(int level);
    String displayName();
    Object makeNBTInternal();
}
