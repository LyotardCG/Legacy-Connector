package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import org.kylebeep.legacyconnector.client.SecondWorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/**
 * While a whole second view is drawn ({@link SecondWorldView#renderWorld}) the level renderer keeps the main view's state: it does not
 * move its view area, rebuild its visibility graph or run its own compile pass for the second camera, and does not capture the frustum.
 * The second view brings its own visible sections and rebuilds the dirty ones among them itself. Changed sections are also handed to
 * legacy renderers that keep render chunks of their own.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererSecondViewMixin {
    @Inject(method = "setupRender", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$keepMainSetup(Camera camera, Frustum frustum, boolean captured, boolean spectator, CallbackInfo ci) {
        if (!SecondWorldView.drawingWholeView()) return;
        org.kylebeep.legacyconnector.compat.SodiumSecondView.shadowPass(camera, frustum);
        ci.cancel();
    }

    @Inject(method = "compileSections", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$keepMainQueue(Camera camera, CallbackInfo ci) {
        if (SecondWorldView.drawingWholeView()) ci.cancel();
        else org.kylebeep.legacyconnector.client.NestedLevelRender.beforeSections(camera, ((LevelRenderer) (Object) this).cullingFrustum);
    }

    /**
     * The depth legacy RenderWorldLastEvent handlers are drawn against ({@link org.kylebeep.legacyconnector.client.WorldLastDepth}). After the call: Iris
     * draws the solid hand before it.
     */
    @Inject(method = "renderLevel", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V",
            args = "ldc=translucent", shift = At.Shift.AFTER), require = 0)
    private void legacyconnector$depthBeforeTranslucent(CallbackInfo ci) {
        org.kylebeep.legacyconnector.client.WorldLastDepth.beforeTranslucent();
    }

    /** Every changed section reaches the legacy renderers that keep render chunks of their own ({@link SecondWorldView#sectionDirty}). */
    @Inject(method = "setSectionDirty(IIIZ)V", at = @At("TAIL"), require = 0)
    private void legacyconnector$sectionDirty(int x, int y, int z, boolean immediate, CallbackInfo ci) {
        SecondWorldView.sectionDirty(x, y, z, immediate);
    }

    /**
     * renderLevel rebinds the main target without setting the viewport after drawing into a window-sized target (the entity outline target's
     * clear, the outline effect, the transparency chain). In the main view both are window-sized; a second view's target is not, so everything
     * drawn after (entities, block entities, particles) would land at the window's scale. During a second view the rebind sets the viewport too.
     */
    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;bindWrite(Z)V"), require = 0)
    private void legacyconnector$secondViewViewport(com.mojang.blaze3d.pipeline.RenderTarget target, boolean setViewport, Operation<Void> original) {
        original.call(target, setViewport || SecondWorldView.drawingWholeView() && target == net.minecraft.client.Minecraft.getInstance().getMainRenderTarget());
    }
}
