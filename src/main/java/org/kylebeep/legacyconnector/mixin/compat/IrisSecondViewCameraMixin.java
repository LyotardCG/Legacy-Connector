package org.kylebeep.legacyconnector.mixin.compat;

import org.joml.Vector3d;
import org.kylebeep.legacyconnector.client.SecondWorldView;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PACK COMPAT (Iris 1.8, checked against 1.8.14; mod id "iris"; not legacy code): Iris keeps the camera positions of this frame and the one before for
 * the pack's motion blur and temporal filters, and moves them on with every level it draws. A second view ({@link SecondWorldView}) is such a level
 * with a camera of its own, so the main view's next frame seemed to have jumped there from the second camera. Each of the two keeps its own positions.
 * Does nothing without Iris.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.CameraUniforms$CameraPositionTracker", remap = false)
public abstract class IrisSecondViewCameraMixin {
    @Shadow(remap = false) @Final private Vector3d shift;
    @Shadow(remap = false) private Vector3d previousCameraPosition;
    @Shadow(remap = false) private Vector3d currentCameraPosition;
    @Shadow(remap = false) private Vector3d previousCameraPositionUnshifted;
    @Shadow(remap = false) private Vector3d currentCameraPositionUnshifted;
    @Unique private boolean legacyconnector$second;
    /** The other view's positions: shift, previous, current, previous and current unshifted. */
    @Unique private Vector3d[] legacyconnector$other;

    @Inject(method = "update()V", at = @At("HEAD"), remap = false, require = 0)
    private void legacyconnector$ownPositions(CallbackInfo ci) {
        boolean second = SecondWorldView.drawingWholeView();
        if (second == legacyconnector$second) return;
        legacyconnector$second = second;
        Vector3d[] next = legacyconnector$other;
        legacyconnector$other = new Vector3d[] {new Vector3d(shift), previousCameraPosition, currentCameraPosition, previousCameraPositionUnshifted,
                currentCameraPositionUnshifted};
        if (next == null) return; // the first second view starts from the main view's
        shift.set(next[0]);
        previousCameraPosition = next[1];
        currentCameraPosition = next[2];
        previousCameraPositionUnshifted = next[3];
        currentCameraPositionUnshifted = next[4];
    }
}
