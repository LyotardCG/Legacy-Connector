package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.phys.Vec3;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Coremod hook site (generic, {@code CoremodSites.Client.SNEAK_RENDER_OFFSET}): 1.7.10 coremods passed how far a sneaking player is drawn lower (0.125 in
 * RenderPlayer.doRender) through a hook; 1.21 draws a crouching player lower by 2/16 of its scale in {@code getRenderOffset}. A no-op without such a hook.
 */
@CoremodHook
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererHookMixin {
    @ModifyReturnValue(method = "getRenderOffset(Lnet/minecraft/client/player/AbstractClientPlayer;F)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"),
            require = 0)
    private Vec3 legacyconnector$coremodSneakOffset(Vec3 offset, AbstractClientPlayer player, float partialTick) {
        if (!CoremodSites.Client.SNEAK_RENDER_OFFSET.listed() || !player.isCrouching()) return offset;
        double factor = CoremodSites.Client.sneakRenderFactor(player);
        return factor == 1.0 ? offset : new Vec3(offset.x, offset.y * factor, offset.z);
    }
}
