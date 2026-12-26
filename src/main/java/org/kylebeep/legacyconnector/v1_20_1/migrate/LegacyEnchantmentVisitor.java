package org.kylebeep.legacyconnector.v1_20_1.migrate;

/** 1.20.1's {@code EnchantmentHelper.EnchantmentVisitor}, which got the enchantment itself (1.21.1: its holder). Mods implement it with a lambda. */
@FunctionalInterface
public interface LegacyEnchantmentVisitor {
    void accept(LegacyEnchantment enchantment, int level);
}
