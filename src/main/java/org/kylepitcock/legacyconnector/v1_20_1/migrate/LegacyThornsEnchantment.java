package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/**
 * 1.20.1's {@code ThornsEnchantment} over {@link LegacyEnchantment}: the costs, maximum level and rules of the original, and its static helpers (the chance
 * and the damage of a thorns hit). The effect of the vanilla enchantment itself is the data-driven 1.21.1 one; the view of {@code minecraft:thorns} has this
 * class, so a mod's mixin of the old class (which items may carry it) applies here.
 */
public class LegacyThornsEnchantment extends LegacyEnchantment {
    public LegacyThornsEnchantment(Rarity rarity, EquipmentSlot... slots) {
        super(rarity, LegacyEnchantmentCategory.ARMOR_CHEST, slots);
    }

    @Override
    public int getMinCost(int level) {
        if (mcc$isView()) return super.getMinCost(level);
        return 10 + 20 * (level - 1);
    }

    @Override
    public int getMaxCost(int level) {
        if (mcc$isView()) return super.getMaxCost(level);
        // 1.20.1 called Enchantment.getMinCost (1 + 10 * level) here, not its own override
        return 1 + level * 10 + 50;
    }

    @Override
    public int getMaxLevel() {
        if (mcc$isView()) return super.getMaxLevel();
        return 3;
    }

    @Override
    public boolean canEnchant(ItemStack stack) {
        if (mcc$isView()) return super.canEnchant(stack);
        return stack.getItem() instanceof ArmorItem || super.canEnchant(stack);
    }

    /** 15 % per enchantment level. */
    public static boolean shouldHit(int level, RandomSource random) {
        return level > 0 && random.nextFloat() < 0.15F * level;
    }

    /** Above level 10 the level minus 10, else 1 to 4 damage. */
    public static int getDamage(int level, RandomSource random) {
        return level > 10 ? level - 10 : 1 + random.nextInt(4);
    }

    /** 1.16's {@code shouldHit(level, Random)} (1.18 changed the random to {@code RandomSource}). */
    public static boolean shouldHit(int level, java.util.Random random) {
        return level > 0 && random.nextFloat() < 0.15F * level;
    }

    /** 1.16's {@code getDamage(level, Random)}. */
    public static int getDamage(int level, java.util.Random random) {
        return level > 10 ? level - 10 : 1 + random.nextInt(4);
    }
}
