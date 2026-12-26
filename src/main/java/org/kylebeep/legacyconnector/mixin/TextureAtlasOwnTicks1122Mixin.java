package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.renderer.texture.TextureAtlas;
import org.kylebeep.legacyconnector.v1_12_2.client.OwnSpriteTicks1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.12.2 sprite classes that redraw their sprite themselves are asked after the game's own animations. */
@Mixin(TextureAtlas.class)
public abstract class TextureAtlasOwnTicks1122Mixin {
    @Shadow
    private int mipLevel;

    @Inject(method = "cycleAnimationFrames()V", at = @At("TAIL"))
    private void legacyconnector$ownTicks1122(CallbackInfo ci) {
        OwnSpriteTicks1122.tick((TextureAtlas) (Object) this, mipLevel);
    }
}
