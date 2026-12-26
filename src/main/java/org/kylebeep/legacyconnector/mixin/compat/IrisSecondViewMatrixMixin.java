package org.kylebeep.legacyconnector.mixin.compat;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.kylebeep.legacyconnector.client.SecondWorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PACK COMPAT (Iris 1.8, checked against 1.8.14; mod id "iris"; not legacy code): {@code gbufferPreviousModelView} and
 * {@code gbufferPreviousProjection} answer the matrix they saw last. The main view and a second view ({@link SecondWorldView}) each keep their own
 * last matrix (see {@link IrisSecondViewCameraMixin}). Does nothing without Iris.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.MatrixUniforms$Previous", remap = false)
public abstract class IrisSecondViewMatrixMixin {
    @Shadow(remap = false) private Matrix4f previous;
    @Unique private boolean legacyconnector$second;
    @Unique private Matrix4f legacyconnector$other;

    @Inject(method = "get()Lorg/joml/Matrix4fc;", at = @At("HEAD"), remap = false, require = 0)
    private void legacyconnector$ownMatrix(CallbackInfoReturnable<Matrix4fc> cir) {
        boolean second = SecondWorldView.drawingWholeView();
        if (second == legacyconnector$second) return;
        legacyconnector$second = second;
        Matrix4f next = legacyconnector$other;
        legacyconnector$other = previous;
        if (next != null) previous = next;
    }
}
