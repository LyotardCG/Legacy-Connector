package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Coremod hook site (generic, {@code CoremodSites.Client.SNEAK_EYE_DROP}): 1.7.10 coremods hook how far sneaking lowered the player's eyes
 * (EntityPlayerSP's ySize 0.2); 1.21's camera moves to the crouching pose's eye height in {@code Camera.tick}. No-op without such hooks.
 */
@CoremodHook
@Mixin(Camera.class)
public abstract class CameraSneakCoremodHookMixin {
    @Shadow
    private Entity entity;

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getEyeHeight()F"), require = 0)
    private float legacyconnector$coremodSneakEyeDrop(float eyeHeight) {
        return CoremodSites.Client.SNEAK_EYE_DROP.listed() ? CoremodSites.Client.sneakEyeHeight(entity, eyeHeight) : eyeHeight;
    }
}
