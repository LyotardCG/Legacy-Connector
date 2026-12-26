package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.world.effect.MobEffectInstance;
import org.kylebeep.legacyconnector.v1_20_1.migrate.EffectStrength1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A negative strength is only ever sent for a legacy mod's effect ({@link EffectStrength1201}); 1.21.1's constructor would make it 0. */
@Mixin(ClientPacketListener.class)
public abstract class ClientEffectStrength1201Mixin {
    @ModifyExpressionValue(method = "handleUpdateMobEffect", at = @At(value = "NEW", target = "net/minecraft/world/effect/MobEffectInstance"))
    private MobEffectInstance legacyconnector$signed(MobEffectInstance effect, @Local(argsOnly = true) ClientboundUpdateMobEffectPacket packet) {
        if (packet.getEffectAmplifier() < 0) ((EffectStrength1201.Given) effect).legacyconnector$sentStrength(packet.getEffectAmplifier());
        return effect;
    }
}
