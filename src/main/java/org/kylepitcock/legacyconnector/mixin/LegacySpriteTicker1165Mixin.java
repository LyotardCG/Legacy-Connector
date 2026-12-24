package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.kylepitcock.legacyconnector.v1_16_5.client.Sprites1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A 1.16 sprite class animates by overriding {@code cycleFrames()}, which 1.16's atlas called every tick; since 1.19.3 an atlas ticks the ticker each
 * sprite makes. A sprite whose class declares {@code cycleFrames()} answers a ticker that runs it ({@link Sprites1165#legacyTicker}); for every other
 * sprite this is one class lookup when its atlas is uploaded.
 */
@Mixin(TextureAtlasSprite.class)
public abstract class LegacySpriteTicker1165Mixin {
    @Inject(method = "createTicker()Lnet/minecraft/client/renderer/texture/TextureAtlasSprite$Ticker;", at = @At("RETURN"), cancellable = true, require = 0)
    private void legacyconnector$legacyTicker(CallbackInfoReturnable<TextureAtlasSprite.Ticker> cir) {
        TextureAtlasSprite.Ticker vanilla = cir.getReturnValue();
        TextureAtlasSprite.Ticker ticker = Sprites1165.legacyTicker((TextureAtlasSprite) (Object) this, vanilla);
        if (ticker != vanilla) cir.setReturnValue(ticker);
    }
}
