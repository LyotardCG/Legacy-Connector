package org.kylepitcock.legacyconnector.mixin;

import com.google.common.collect.Lists;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrownPotion;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyPotionSplash;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The splash of a translated 1.20.1 thrown potion that overrides {@code applySplash} runs the override ({@link LegacyPotionSplash}). */
@Mixin(ThrownPotion.class)
public abstract class ThrownPotionLegacySplash1201Mixin {
    @Shadow
    private void applySplash(Iterable<MobEffectInstance> effects, Entity hit) {}

    @Redirect(method = "onHit", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/ThrownPotion;applySplash(Ljava/lang/Iterable;Lnet/minecraft/world/entity/Entity;)V"))
    private void legacyconnector$legacySplash(ThrownPotion self, Iterable<MobEffectInstance> effects, Entity hit) {
        if (self instanceof LegacyPotionSplash legacy) legacy.applySplash(Lists.newArrayList(effects), hit);
        else applySplash(effects, hit);
    }
}
