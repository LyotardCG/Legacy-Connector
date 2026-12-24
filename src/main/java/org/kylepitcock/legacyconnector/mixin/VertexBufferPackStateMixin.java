package org.kylepitcock.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
import org.kylepitcock.legacyconnector.compat.IrisFixedState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A legacy render state's alpha test and fog reach the shader pack program that draws it ({@link IrisFixedState}): written after the program's
 * {@code apply()} and put back after the draw, before its {@code clear()}; a {@code GL_NEVER} alpha test skips the draw. Nothing runs without a
 * shader pack or an armed legacy state.
 */
@Mixin(VertexBuffer.class)
public abstract class VertexBufferPackStateMixin {
    @Inject(method = "_drawWithShader", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$packState(Matrix4f modelView, Matrix4f projection, ShaderInstance shader, CallbackInfo ci) {
        if (IrisFixedState.skipDraw()) ci.cancel();
    }

    @Inject(method = "_drawWithShader", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ShaderInstance;apply()V", shift = At.Shift.AFTER), require = 0)
    private void legacyconnector$packStateApplied(Matrix4f modelView, Matrix4f projection, ShaderInstance shader, CallbackInfo ci) {
        IrisFixedState.afterApply(shader);
    }

    @Inject(method = "_drawWithShader", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ShaderInstance;clear()V"), require = 0)
    private void legacyconnector$packStateDrawn(Matrix4f modelView, Matrix4f projection, ShaderInstance shader, CallbackInfo ci) {
        IrisFixedState.afterDraw();
    }
}
