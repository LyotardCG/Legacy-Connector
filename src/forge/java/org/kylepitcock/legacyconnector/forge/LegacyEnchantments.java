package org.kylepitcock.legacyconnector.forge;

import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import org.kylepitcock.legacyconnector.core.registry.LegacyRegistrar;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.EntityBridge1122;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.Enchantments1122;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.Stacks1122;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.Enchantments1710;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.EntityBridge;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.ItemBridge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Mod enchantments in 1.20.1's enchantment registry. The layer describes them as data pack files (Enchantments1122, Enchantments1710), which
 * only 1.21 reads: here each one is a registered enchantment, under the same id, that asks the mod's object.
 */
public final class LegacyEnchantments {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Enchantments");

    private LegacyEnchantments() {}

    /** Registers the ones not registered yet; called while the registries are open. */
    public static void register() {
        int n = 0;
        for (var e : Registries1122.ENCHANTMENTS.getValues()) {
            var name = e == null ? null : e.getRegistryName();
            if (name != null && !"minecraft".equals(name.getNamespace())) n += add(Enchantments1122.modernId(name), () -> new Host1122(e));
        }
        for (var e : legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment.enchantmentsList) {
            if (e != null) n += add(Enchantments1710.modernId(e), () -> new Host1710(e));
        }
        if (n > 0) LOG.info("Registered {} legacy mod enchantment(s)", n);
    }

    private static int add(ResourceLocation id, Supplier<Enchantment> host) {
        if (id == null || BuiltInRegistries.ENCHANTMENT.containsKey(id)) return 0;
        try {
            LegacyRegistrar.register(BuiltInRegistries.ENCHANTMENT, id, host.get());
            return 1;
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("Could not register the enchantment {}", id, e);
            return 0;
        }
    }

    /** shortcut: a mod's own type counts as BREAKABLE for mods that read the category; what it fits is always asked of the mod. */
    private static EnchantmentCategory category(String legacy) {
        String name = legacy.equalsIgnoreCase("armor_torso") ? "ARMOR_CHEST" : legacy.toUpperCase(java.util.Locale.ROOT);
        for (EnchantmentCategory c : EnchantmentCategory.values()) if (c.name().equals(name)) return c;
        return EnchantmentCategory.BREAKABLE;
    }

    private abstract static class Host extends Enchantment {
        private boolean reported;

        Host(Rarity rarity, EnchantmentCategory category, EquipmentSlot[] slots) {
            super(rarity, category, slots);
        }

        /** The mod's answer, or the fallback when its code fails (told once). */
        final <T> T ask(T fallback, Supplier<T> legacy) {
            try {
                T value = legacy.get();
                return value == null ? fallback : value;
            } catch (RuntimeException | LinkageError e) {
                if (!reported) LOG.warn("The enchantment {} failed", BuiltInRegistries.ENCHANTMENT.getKey(this), e);
                reported = true;
                return fallback;
            }
        }

        @Override
        public final boolean canEnchant(ItemStack stack) {
            return !stack.isEmpty() && fits(stack);
        }

        @Override
        public final boolean canApplyAtEnchantingTable(ItemStack stack) {
            return !stack.isEmpty() && fitsAtTable(stack);
        }

        abstract boolean fits(ItemStack stack);

        abstract boolean fitsAtTable(ItemStack stack);
    }

    private static final class Host1122 extends Host {
        private final legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment legacy;
        private final boolean ownName;

        Host1122(legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment legacy) {
            super(legacy.getRarity() == null ? Rarity.VERY_RARE : Rarity.valueOf(legacy.getRarity().name()),
                    category(legacy.type == null ? "" : legacy.type.name()),
                    java.util.Arrays.stream(legacy.mcc$slots()).filter(java.util.Objects::nonNull).map(s -> EquipmentSlot.valueOf(s.name())).toArray(EquipmentSlot[]::new));
            this.legacy = legacy;
            this.ownName = Enchantments1710.overridesTranslatedName(legacy.getClass());
        }

        @Override public int getMinLevel() { return ask(1, legacy::getMinLevel); }
        @Override public int getMaxLevel() { return ask(1, legacy::getMaxLevel); }
        @Override public int getMinCost(int level) { return ask(super.getMinCost(level), () -> legacy.getMinEnchantability(level)); }
        @Override public int getMaxCost(int level) { return ask(super.getMaxCost(level), () -> legacy.getMaxEnchantability(level)); }
        @Override public boolean isTreasureOnly() { return ask(false, legacy::isTreasureEnchantment); }
        @Override public boolean isCurse() { return ask(false, legacy::isCurse); }
        @Override public boolean isAllowedOnBooks() { return ask(true, legacy::isAllowedOnBooks); }
        @Override public String getDescriptionId() { return ask(super.getDescriptionId(), legacy::getName); }
        @Override boolean fits(ItemStack stack) { return ask(false, () -> legacy.canApply(Stacks1122.fromModern(stack))); }
        @Override boolean fitsAtTable(ItemStack stack) { return ask(false, () -> legacy.canApplyAtEnchantingTable(Stacks1122.fromModern(stack))); }

        @Override
        public Component getFullname(int level) {
            return ownName ? ask(super.getFullname(level), () -> Component.literal(legacy.getTranslatedName(level)).withStyle(net.minecraft.ChatFormatting.GRAY))
                    : super.getFullname(level);
        }

        @Override
        protected boolean checkCompatibility(Enchantment other) {
            if (other == this) return false;
            var o = Enchantments1122.legacy(BuiltInRegistries.ENCHANTMENT.getKey(other));
            return o == null || ask(true, () -> legacy.isCompatibleWith(o));
        }

        @Override
        public int getDamageProtection(int level, DamageSource source) {
            return ask(0, () -> legacy.calcModifierDamage(level, legacyconnector.v1_12_2.net.minecraft.util.DamageSource.mcc$of(source)));
        }

        @Override
        public float getDamageBonus(int level, MobType type) {
            var kind = legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureAttribute.UNDEFINED;
            if (type == MobType.UNDEAD) kind = legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureAttribute.UNDEAD;
            else if (type == MobType.ARTHROPOD) kind = legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureAttribute.ARTHROPOD;
            else if (type == MobType.ILLAGER) kind = legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureAttribute.ILLAGER;
            var k = kind;
            return ask(0.0F, () -> legacy.calcDamageByCreature(level, k));
        }

        @Override
        public void doPostAttack(LivingEntity attacker, Entity target, int level) {
            effect(attacker, target, (user, other) -> legacy.onEntityDamaged(user, other, level));
        }

        @Override
        public void doPostHurt(LivingEntity target, Entity attacker, int level) {
            effect(target, attacker, (user, other) -> legacy.onUserHurt(user, other, level));
        }

        private void effect(LivingEntity user, Entity other, java.util.function.BiConsumer<legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase,
                legacyconnector.v1_12_2.net.minecraft.entity.Entity> run) {
            ask(null, () -> {
                if (EntityBridge1122.wrap(user) instanceof legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase u) {
                    run.accept(u, other == null ? null : EntityBridge1122.wrap(other));
                }
                return null;
            });
            Stacks1122.flushViews();
        }
    }

    /** 1.4.7 to 1.7.10; a name of its own is shown by EnchantmentNames1710Mixin. */
    private static final class Host1710 extends Host {
        private final legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment legacy;

        Host1710(legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment legacy) {
            super(legacy.getWeight() >= 10 ? Rarity.COMMON : legacy.getWeight() >= 5 ? Rarity.UNCOMMON : legacy.getWeight() >= 2 ? Rarity.RARE : Rarity.VERY_RARE,
                    category(legacy.type == null ? "" : legacy.type.name()), EquipmentSlot.values());
            this.legacy = legacy;
        }

        private static legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack(ItemStack modern) {
            return legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(modern);
        }

        @Override public int getMinLevel() { return ask(1, legacy::getMinLevel); }
        @Override public int getMaxLevel() { return ask(1, legacy::getMaxLevel); }
        @Override public int getMinCost(int level) { return ask(super.getMinCost(level), () -> legacy.getMinEnchantability(level)); }
        @Override public int getMaxCost(int level) { return ask(super.getMaxCost(level), () -> legacy.getMaxEnchantability(level)); }
        @Override public boolean isAllowedOnBooks() { return ask(true, legacy::isAllowedOnBooks); }
        @Override public String getDescriptionId() { return ask(super.getDescriptionId(), legacy::getName); }
        @Override boolean fits(ItemStack stack) { return ask(false, () -> legacy.canApply(stack(stack))); }
        @Override boolean fitsAtTable(ItemStack stack) { return ask(false, () -> legacy.canApplyAtEnchantingTable(stack(stack))); }

        @Override
        protected boolean checkCompatibility(Enchantment other) {
            if (other == this) return false;
            Integer id = ItemBridge.enchantmentId(BuiltInRegistries.ENCHANTMENT.getKey(other));
            var o = id == null ? null : legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment.enchantmentsList[id];
            return o == null || ask(true, () -> legacy.canApplyTogether(o) && o.canApplyTogether(legacy));
        }

        @Override
        public int getDamageProtection(int level, DamageSource source) {
            return ask(0, () -> legacy.calcModifierDamage(level, legacyconnector.v1_7_10.net.minecraft.util.DamageSource.mcc$wrap(source)));
        }

        @Override
        public float getDamageBonus(int level, MobType type) {
            var kind = type == MobType.UNDEAD ? legacyconnector.v1_7_10.net.minecraft.entity.EnumCreatureAttribute.UNDEAD
                    : type == MobType.ARTHROPOD ? legacyconnector.v1_7_10.net.minecraft.entity.EnumCreatureAttribute.ARTHROPOD
                    : legacyconnector.v1_7_10.net.minecraft.entity.EnumCreatureAttribute.UNDEFINED;
            return ask(0.0F, () -> legacy.func_152376_a(level, kind));
        }

        @Override
        public void doPostAttack(LivingEntity attacker, Entity target, int level) {
            ask(null, () -> {
                if (EntityBridge.wrap(attacker) instanceof legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase u) {
                    legacy.func_151368_a(u, target == null ? null : EntityBridge.wrap(target), level);
                }
                return null;
            });
        }

        @Override
        public void doPostHurt(LivingEntity target, Entity attacker, int level) {
            ask(null, () -> {
                if (EntityBridge.wrap(target) instanceof legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase u) {
                    legacy.func_151367_b(u, attacker == null ? null : EntityBridge.wrap(attacker), level);
                }
                return null;
            });
        }
    }
}
