package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.shaders.BlendMode;
import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.20.1 applies a shader's own blend mode over the render type's when it draws; 1.21.1, which the layer's shaders are written for, does
 * not. They name none, which is "blending off": the background of a legacy name tag came out solid black.
 */
@Mixin(ShaderInstance.class)
abstract class ShaderInstanceOwnBlendMixin {
    @WrapOperation(method = "apply", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/shaders/BlendMode;apply()V"))
    private void legacyconnector$keepRenderTypeBlend(BlendMode mode, Operation<Void> original) {
        if (!((ShaderInstance) (Object) this).getName().startsWith("legacyconnector:")) original.call(mode);
    }
}
