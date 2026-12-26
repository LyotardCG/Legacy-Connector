package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.world.effect.MobEffectInstance;
import org.kylebeep.legacyconnector.v1_20_1.migrate.EffectStrength1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The strength of a legacy mod's effect goes to the client as the signed byte it was ({@link EffectStrength1201}); the packet's own number may be negative. */
@Mixin(ClientboundUpdateMobEffectPacket.class)
public abstract class EffectStrengthPacket1201Mixin {
    @ModifyExpressionValue(method = "<init>(ILnet/minecraft/world/effect/MobEffectInstance;Z)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/effect/MobEffectInstance;getAmplifier()I"))
    private int legacyconnector$signed(int strength, @Local(argsOnly = true) MobEffectInstance effect) {
        return EffectStrength1201.sent(effect, strength);
    }
}
