package org.kylebeep.legacyconnector.mixin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.kylebeep.legacyconnector.v1_20_1.EnchantmentQueries1201;
import org.kylebeep.legacyconnector.v1_20_1.migrate.HolderCompat;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyEnchantment;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Query methods 1.21.1 removed from {@code EnchantmentHelper} (enchantments became data), put back so that 1.20.1 mods' injections into them still have a
 * target ({@code E} rows of {@code forward/1.20.1/mixin-targets.tsv}). Applied before mods' mixins (priority), each answers what vanilla 1.21.1 itself adds
 * nothing to (real enchantments act through their data components); the layer asks them where 1.20.1 did ({@code LegacyQueries1201}).
 */
@Mixin(value = EnchantmentHelper.class, priority = 100)
public abstract class LegacyQueryMethodsMixin {
    /** 1.20.1's {@code EnchantmentHelper.getFireAspect(LivingEntity)}: seconds on fire / 4 a melee hit adds, beyond the enchantments themselves. */
    private static int getFireAspect(LivingEntity entity) {
        return EnchantmentQueries1201.changedLevel(Enchantments.FIRE_ASPECT, entity);
    }

    /**
     * 1.20.1's {@code EnchantmentHelper.hasAquaAffinity(LivingEntity)}: mining underwater is not slowed. 1.21.1's Aqua Affinity raises the submerged mining
     * speed attribute to 1 (full speed), so that is the answer here.
     */
    private static boolean hasAquaAffinity(LivingEntity entity) {
        AttributeInstance attribute = entity.getAttribute(Attributes.SUBMERGED_MINING_SPEED);
        return attribute != null && attribute.getValue() >= 1.0;
    }

    /** 1.20.1's {@code EnchantmentHelper.getMobLooting(LivingEntity)}: the looting level of a killer ({@code EnchantmentQueries1201} asks these three). */
    private static int getMobLooting(LivingEntity entity) {
        return EnchantmentQueries1201.plainLooting(entity);
    }

    /** 1.20.1's {@code EnchantmentHelper.getSweepingDamageRatio(LivingEntity)}: 1.21.1's attribute of that name, for the level the hooks give. */
    private static float getSweepingDamageRatio(LivingEntity entity) {
        AttributeInstance attribute = entity.getAttribute(Attributes.SWEEPING_DAMAGE_RATIO);
        return attribute == null ? 0.0F : (float) EnchantmentQueries1201.attribute(entity, Attributes.SWEEPING_DAMAGE_RATIO, attribute.getValue());
    }

    /** 1.20.1's {@code EnchantmentHelper.getDepthStrider(LivingEntity)}: the level on the entity's armour, asked where water slows it. */
    private static int getDepthStrider(LivingEntity entity) {
        return org.kylebeep.legacyconnector.v1_20_1.migrate.MiddleCompat.getDepthStrider(entity);
    }

    /** 1.20.1's {@code EnchantmentHelper.getSneakingSpeedBonus(LivingEntity)}: what 1.21.1's sneaking speed attribute has beyond its base. */
    private static float getSneakingSpeedBonus(LivingEntity entity) {
        return EnchantmentQueries1201.plainSneaking(entity);
    }

    /** 1.20.1's {@code EnchantmentHelper.getEnchantmentLevel(Enchantment, LivingEntity)}, its body unchanged: mods add stacks to the values. */
    private static int getEnchantmentLevel(LegacyEnchantment enchantment, LivingEntity entity) {
        Collection<ItemStack> stacks = enchantment.getSlotItems(entity).values();
        if (stacks == null) return 0;
        int best = 0;
        for (ItemStack stack : stacks) {
            int level = HolderCompat.stackEnchantmentLevel(stack, enchantment);
            if (level > best) best = level;
        }
        return best;
    }

    /** 1.20.1's {@code EnchantmentHelper.getRandomItemWith(Enchantment, LivingEntity, Predicate)}, its body unchanged. */
    private static Map.Entry<EquipmentSlot, ItemStack> getRandomItemWith(LegacyEnchantment enchantment, LivingEntity entity, Predicate<ItemStack> filter) {
        Map<EquipmentSlot, ItemStack> map = enchantment.getSlotItems(entity);
        if (map.isEmpty()) return null;
        List<Map.Entry<EquipmentSlot, ItemStack>> found = new ArrayList<>();
        for (Map.Entry<EquipmentSlot, ItemStack> entry : map.entrySet()) {
            ItemStack stack = entry.getValue();
            if (!stack.isEmpty() && HolderCompat.stackEnchantmentLevel(stack, enchantment) > 0 && filter.test(stack)) found.add(entry);
        }
        return found.isEmpty() ? null : found.get(entity.getRandom().nextInt(found.size()));
    }
}
