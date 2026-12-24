package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Coremod hook sites (generic, {@code CoremodSites.Client.ATTACK_KEY} and {@code USE_KEY}): 1.7.10 coremods passed each read of the attack and use keys
 * in Minecraft.runTick's mouse button handling through a hook that answers the key that counts. 1.21's {@code handleKeybinds} reads {@code keyAttack} and
 * {@code keyUse} for the same steps (release, clicks, held use, held attack). A no-op without such hooks. Client only.
 */
@CoremodHook
@Mixin(Minecraft.class)
public abstract class ClientClickKeysHookMixin {
    @ModifyExpressionValue(method = "handleKeybinds", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;keyAttack:Lnet/minecraft/client/KeyMapping;",
            opcode = Opcodes.GETFIELD), require = 0)
    private KeyMapping legacyconnector$coremodAttackKey(KeyMapping key) {
        return CoremodSites.Client.ATTACK_KEY.listed() ? CoremodSites.Client.clickKey(CoremodSites.Client.ATTACK_KEY, key) : key;
    }

    @ModifyExpressionValue(method = "handleKeybinds", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;keyUse:Lnet/minecraft/client/KeyMapping;",
            opcode = Opcodes.GETFIELD), require = 0)
    private KeyMapping legacyconnector$coremodUseKey(KeyMapping key) {
        return CoremodSites.Client.USE_KEY.listed() ? CoremodSites.Client.clickKey(CoremodSites.Client.USE_KEY, key) : key;
    }
}
