package org.kylepitcock.legacyconnector.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.kylepitcock.legacyconnector.v1_20_1.ForgeSpriteLoaders1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A Forge 1.19.2 mod's sprite class wrote its image in {@code upload}, each time the sprite was uploaded to the atlas (the first frame, then each frame
 * change of an animation: a procedural texture evolves there). Here the same moment is the contents' upload; the mod's {@code upload} runs on the
 * contents' images first ({@link ForgeSpriteLoaders1201#uploading}). Nothing happens for any other sprite.
 */
@Mixin(SpriteContents.class)
public abstract class SpriteContentsUpload1192Mixin {
    @Inject(method = "upload(IIII[Lcom/mojang/blaze3d/platform/NativeImage;)V", at = @At("HEAD"), require = 0)
    private void legacyconnector$upload1192(int x, int y, int frameX, int frameY, NativeImage[] images, CallbackInfo ci) {
        ForgeSpriteLoaders1201.uploading((SpriteContents) (Object) this, frameX, frameY, images);
    }
}
