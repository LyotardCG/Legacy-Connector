package org.kylepitcock.legacyconnector.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import org.kylepitcock.legacyconnector.core.glsl.GlCurrentColour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Setting the shader colour (the game's code, or a legacy {@code RenderSystem.color4f}, which in 1.16 was a GL colour call) sets GL's current colour
 * too, as 1.16's code set GL's colour before its own draws ({@link GlCurrentColour}). Nothing changes for the game's draws.
 */
@Mixin(RenderSystem.class)
public abstract class RenderSystemCurrentColourMixin {
    @Inject(method = "_setShaderColor", at = @At("HEAD"), require = 0)
    private static void legacyconnector$currentColour(float red, float green, float blue, float alpha, CallbackInfo ci) {
        GlCurrentColour.followShader(red, green, blue, alpha);
    }
}
