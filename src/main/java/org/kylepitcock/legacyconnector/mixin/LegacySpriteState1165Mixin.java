package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.kylepitcock.legacyconnector.v1_16_5.client.InterpolationData1165;
import org.kylepitcock.legacyconnector.v1_16_5.client.Sprites1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** 1.16's {@code TextureAtlasSprite.interpolationData} field, kept on the sprite (a map would keep a sprite alive through its blend's outer reference). */
@Mixin(TextureAtlasSprite.class)
public abstract class LegacySpriteState1165Mixin implements Sprites1165.State {
    @Unique
    private InterpolationData1165 legacyconnector$interpolation;

    @Override
    public InterpolationData1165 legacyconnector$interpolationData() {
        return legacyconnector$interpolation;
    }

    @Override
    public void legacyconnector$setInterpolationData(InterpolationData1165 data) {
        legacyconnector$interpolation = data;
    }
}
