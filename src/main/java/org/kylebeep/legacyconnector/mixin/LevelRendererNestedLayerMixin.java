package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
import org.kylebeep.legacyconnector.client.NestedLevelRender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The terrain layers of a level view nested in the frame ({@link NestedLevelRender#layer}). At the call and not in {@code renderSectionLayer}: Iris
 * refuses a layer it does not know at the head of that method, and Sodium replaces its body. Priority 100: this wrap is the innermost one, so it
 * sees the layer a mod's own injector handed on.
 */
@Mixin(value = LevelRenderer.class, priority = 100)
public abstract class LevelRendererNestedLayerMixin {
    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderSectionLayer(Lnet/minecraft/client/renderer/RenderType;DDDLorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V"),
            require = 0)
    private void legacyconnector$nestedLayer(LevelRenderer renderer, RenderType type, double x, double y, double z, Matrix4f view, Matrix4f projection,
            Operation<Void> original) {
        RenderType drawn = NestedLevelRender.layer(type);
        try {
            original.call(renderer, drawn, x, y, z, view, projection);
        } finally {
            NestedLevelRender.layerDone();
        }
    }
}
