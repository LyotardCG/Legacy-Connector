package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.Camera;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.CoremodSites1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Coremod hook site (generic, {@code CoremodSites1122.CAMERA_ZOOM}): 1.12.2 coremods put a hook into {@code EntityRenderer.orientCamera} that rescales the
 * third-person camera distance. A no-op without such a hook. Client only.
 */
@CoremodHook
@Mixin(Camera.class)
public abstract class CameraZoomHookMixin {
    @ModifyVariable(method = "getMaxZoom", at = @At("HEAD"), argsOnly = true, require = 0)
    private double legacyconnector$coremodCameraZoom(double distance) { // Forge 1.20.1: getMaxZoom(double)
        return CoremodSites1122.CAMERA_ZOOM.listed() ? CoremodSites1122.cameraZoom((float) distance) : distance;
    }
}
