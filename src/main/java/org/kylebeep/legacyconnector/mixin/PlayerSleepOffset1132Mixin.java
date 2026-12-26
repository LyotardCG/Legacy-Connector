package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.phys.Vec3;
import org.kylebeep.legacyconnector.v1_13_2.migrate.OldFields1132;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.13's {@code player.renderOffsetY} for a sleeping player. The offset is asked for before the render event in which mods set it, so a new value shows
 * one frame later. Applied only with a 1.13.2 mod ({@code LegacyMixinPlugin}).
 */
@Mixin(PlayerRenderer.class)
public abstract class PlayerSleepOffset1132Mixin {
    @Inject(method = "getRenderOffset(Lnet/minecraft/client/player/AbstractClientPlayer;F)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true)
    private void legacyconnector$lowerSleeper(AbstractClientPlayer player, float partialTicks, CallbackInfoReturnable<Vec3> cir) {
        float y = OldFields1132.renderOffsetY(player);
        if (y != 0 && player.isSleeping()) cir.setReturnValue(cir.getReturnValue().add(0, y, 0));
    }
}
