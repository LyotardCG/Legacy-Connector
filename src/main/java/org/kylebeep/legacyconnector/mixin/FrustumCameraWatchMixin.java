package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.culling.Frustum;
import org.kylebeep.legacyconnector.client.CameraWatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The search for a frustum around the camera ends for a camera that has none ({@link CameraWatch}). */
@Mixin(Frustum.class)
public abstract class FrustumCameraWatchMixin {
    @Shadow private double camX;
    @Shadow private double camY;
    @Shadow private double camZ;
    @Unique private int legacyconnector$steps;

    @Inject(method = "offsetToFullyIncludeCameraCube", at = @At("HEAD"), require = 0)
    private void legacyconnector$searchStarts(int offset, CallbackInfoReturnable<Frustum> cir) {
        legacyconnector$steps = 0;
    }

    @ModifyExpressionValue(method = "offsetToFullyIncludeCameraCube", at = @At(value = "INVOKE",
            target = "Lorg/joml/FrustumIntersection;intersectAab(FFFFFF)I"), require = 0)
    private int legacyconnector$searchEnds(int result) {
        // -2 (FrustumIntersection.INSIDE) is the answer the loop waits for
        return result != -2 && CameraWatch.endless(legacyconnector$steps++, ((Frustum) (Object) this).matrix, camX, camY, camZ) ? -2 : result;
    }
}
