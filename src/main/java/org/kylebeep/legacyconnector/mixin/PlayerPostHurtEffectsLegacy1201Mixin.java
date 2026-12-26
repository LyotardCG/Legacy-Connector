package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ApiCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.20.1's {@code Player.attack} called {@code EnchantmentHelper.doPostHurtEffects(victim, player)} once for a hit of a living target, right after
 * {@code setLastHurtMob}, on both sides; mods inject at that call (gloves that wear with each hit). 1.21.1 has {@code doPostAttackEffects} instead: on the
 * server only, after the weapon's own hook, for any target and again for each swept entity. {@link #lc$postHurtEffects} makes the old call at the old
 * place (the layer's stand-in does nothing itself: 1.21.1 runs the enchantments); translation moves mods' injectors at the call into it (S row of
 * {@code forward/1.20.1/mixin-targets.tsv}). An injector that cancels ends the attack there, as it did. Applied before mods' mixins.
 */
@Mixin(value = Player.class, priority = 100)
public abstract class PlayerPostHurtEffectsLegacy1201Mixin {
    @Unique
    private boolean lc$postHurtEnded;

    @Unique
    public void lc$postHurtEffects(Entity target) {
        if (target instanceof LivingEntity victim) ApiCompat.doPostHurtEffects(victim, (Player) (Object) this);
        this.lc$postHurtEnded = true;
    }

    @Inject(method = "attack", cancellable = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;setLastHurtMob(Lnet/minecraft/world/entity/Entity;)V", shift = At.Shift.AFTER))
    private void lc$callPostHurtEffects(Entity target, CallbackInfo ci) {
        this.lc$postHurtEnded = false;
        ApiCompat.atPlayerHit(target, () -> this.lc$postHurtEffects(target));
        if (!this.lc$postHurtEnded) ci.cancel();
    }
}
