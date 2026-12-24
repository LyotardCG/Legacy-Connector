package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.BlockItem1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Minecraft 1.19.2 and older had a per-instance "no counter" flag on effects ({@code MobEffectInstance.setNoCounter}): {@code MobEffectUtil.formatDuration}
 * answered "**:**" for such an effect instead of its time, in the inventory's effect list and wherever a mod asked for the text. 1.21.1 has no such flag;
 * the layer keeps the flag a legacy mod sets per instance ({@code BlockItem1165}) and answers the text as the old versions did. Instances no legacy mod
 * marked are untouched.
 */
@Mixin(MobEffectUtil.class)
public abstract class MobEffectNoCounterLegacyMixin {
    @Inject(method = "formatDuration", at = @At("HEAD"), cancellable = true)
    private static void legacyconnector$noCounter(MobEffectInstance effect, float durationFactor, float ticksPerSecond, CallbackInfoReturnable<Component> cir) {
        if (!effect.isInfiniteDuration() && BlockItem1165.isNoCounter(effect)) cir.setReturnValue(Component.literal("**:**"));
    }
}
