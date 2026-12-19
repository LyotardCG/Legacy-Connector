package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.CoremodSitesMore1122;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Coremod hook sites (generic, {@code CoremodSitesMore1122.USER_HURT}, {@code TARGET_DAMAGED}): 1.12.2 coremods call hooks last thing in {@code EnchantmentHelper.applyThornEnchantments} and {@code applyArthropodEnchantments}; 1.21 runs both kinds of effects in {@code doPostAttackEffects}. A no-op without such a hook.
 */
@CoremodHook
@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperHook1122Mixin {
    // 1.20.1 runs the attacker-side effects in doPostDamageEffects(attacker, target), once per hit like 1.21's doPostAttackEffects
    @Inject(method = "doPostDamageEffects", at = @At("TAIL"), require = 0)
    private static void legacyconnector$coremodPostAttack(net.minecraft.world.entity.LivingEntity attacker, Entity target, CallbackInfo ci) {
        if (attacker == null || !(CoremodSitesMore1122.USER_HURT.listed() || CoremodSitesMore1122.TARGET_DAMAGED.listed())) return;
        DamageSource source = attacker instanceof net.minecraft.world.entity.player.Player p ? attacker.damageSources().playerAttack(p) : attacker.damageSources().mobAttack(attacker);
        CoremodSitesMore1122.postAttack(target, source);
    }
}
