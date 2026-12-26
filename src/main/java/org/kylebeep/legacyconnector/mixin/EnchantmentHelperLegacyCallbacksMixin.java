package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.kylebeep.legacyconnector.core.EnchantmentCalls;
import org.kylebeep.legacyconnector.core.HitSide;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EnchantmentGetters1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Enchantments1122;
import org.kylebeep.legacyconnector.v1_20_1.EnchantmentQueries1201;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyEnchantmentViews;
import org.kylebeep.legacyconnector.v1_7_10.bridge.Enchantments1710;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Armour protection and after-hit effects of legacy mods' own enchantments ({@code calcModifierDamage} / {@code getDamageProtection},
 * {@code onUserHurt} / {@code doPostHurt}, {@code onEntityDamaged} / {@code doPostAttack}). 1.21.1 takes both from an enchantment's data, which cannot
 * call the mod: the entries the layer writes for them have no combat effects, so nothing counts twice; vanilla's enchantments stay 1.21.1's.
 * The priority is below the coremod sites on the same methods: their hooks get the total with these points.
 */
@Mixin(value = EnchantmentHelper.class, priority = 900)
public abstract class EnchantmentHelperLegacyCallbacksMixin {
    @ModifyReturnValue(method = "getDamageProtection", at = @At("RETURN"), require = 0)
    private static float legacyconnector$enchantmentProtection(float total, ServerLevel level, LivingEntity entity, DamageSource source) {
        if (LegacyMods.hasFamily("1.12.2")) total += Enchantments1122.protection(entity, source);
        if (LegacyMods.hasFamily("1.7.10")) total += Enchantments1710.protection(entity, source);
        return total + LegacyEnchantmentViews.ownProtection(entity, source);
    }

    /** The levels mods' hooks on the old enchantment getters give ({@code EnchantmentGetters1122}, {@code EnchantmentQueries1201}); nothing without one. */
    @ModifyReturnValue(method = "getEnchantmentLevel(Lnet/minecraft/core/Holder;Lnet/minecraft/world/entity/LivingEntity;)I", at = @At("RETURN"), require = 0)
    private static int legacyconnector$hookedLevel(int level, Holder<Enchantment> enchantment, LivingEntity entity) {
        if (LegacyMods.hasFamily("1.12.2")) level = EnchantmentGetters1122.level(enchantment, entity, level);
        return EnchantmentQueries1201.looting(enchantment, entity, EnchantmentQueries1201.level(enchantment, entity, level));
    }

    @ModifyReturnValue(method = "getFishingTimeReduction", at = @At("RETURN"), require = 0)
    private static float legacyconnector$hookedLure(float seconds, ServerLevel level, ItemStack rod, Entity entity) {
        return LegacyMods.hasFamily("1.12.2") ? EnchantmentGetters1122.lure(rod, seconds) : seconds;
    }

    @ModifyReturnValue(method = "getFishingLuckBonus", at = @At("RETURN"), require = 0)
    private static int legacyconnector$hookedFishingLuck(int luck, ServerLevel level, ItemStack rod, Entity entity) {
        return LegacyMods.hasFamily("1.12.2") ? EnchantmentGetters1122.fishingLuck(rod, luck) : luck;
    }

    /** A 1.20.1 mod's {@code doPostDamageEffects} asks the attacker's enchantments only. The hurt side's own call passes no weapon, so it asks no attacker. */
    @WrapWithCondition(method = "doPostAttackEffectsWithItemSource", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;runIterationOnEquipment(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentInSlotVisitor;)V"))
    private static boolean legacyconnector$askHurt(LivingEntity hurt, EnchantmentHelper.EnchantmentInSlotVisitor visitor, @Local(argsOnly = true) DamageSource source) {
        return HitSide.VICTIM.asked(source);
    }

    /** The hurt entity's enchantments first, then the attacker's, as in every old version. */
    @Inject(method = "doPostAttackEffectsWithItemSource", at = @At("TAIL"), require = 0)
    private static void legacyconnector$enchantmentsAfterHit(ServerLevel level, Entity target, DamageSource source, ItemStack weapon, CallbackInfo ci) {
        if (EnchantmentCalls.takeSwept(target)) return;
        if (!(source.getEntity() instanceof LivingEntity attacker)) {
            // 1.20.1's game made its two calls for a living attacker only, but a mod's own doPostHurtEffects took any entity, or none
            if (HitSide.VICTIM.alone(source)) LegacyEnchantmentViews.ownAfterHit(target, source.getEntity(), true, false);
            return;
        }
        boolean askHurt = HitSide.VICTIM.asked(source), askAttacker = HitSide.ATTACKER.asked(source);
        if (LegacyMods.hasFamily("1.12.2")) {
            Enchantments1122.afterHit(target, attacker, askHurt, askAttacker);
            if (askAttacker) EnchantmentGetters1122.fire(target, attacker, source.getDirectEntity());
        }
        if (LegacyMods.hasFamily("1.7.10")) Enchantments1710.afterHit(target, attacker, askHurt, askAttacker);
        LegacyEnchantmentViews.ownAfterHit(target, attacker, askHurt, askAttacker);
    }
}
