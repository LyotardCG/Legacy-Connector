package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.kylebeep.legacyconnector.mixinplugin.CoremodHook;
import org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodSites1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Coremod hook site (generic, {@code CoremodSites1122.SKY_COLOR}): 1.12.2 coremods put a hook into {@code EntityRenderer.updateFogColor} that answers the
 * sky colour of a world (dimensions with their own sky). A no-op without such a hook. Client only.
 */
@CoremodHook
@Mixin(ClientLevel.class)
public abstract class ClientLevelViewHookMixin {
    // around the whole method: a mod that answers it early from a cache (a performance mod does) returns before a hook at RETURN
    @WrapMethod(method = "getSkyColor", require = 0)
    private Vec3 legacyconnector$coremodSkyColor(Vec3 cameraPos, float partialTick, Operation<Vec3> original) {
        Vec3 own = original.call(cameraPos, partialTick);
        return CoremodSites1122.SKY_COLOR.listed() ? CoremodSites1122.viewColor(CoremodSites1122.SKY_COLOR, (ClientLevel) (Object) this, own) : own;
    }
}
