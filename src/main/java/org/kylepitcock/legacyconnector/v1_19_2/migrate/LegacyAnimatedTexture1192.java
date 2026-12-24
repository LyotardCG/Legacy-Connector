package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.List;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * The base of a Forge 1.18.2/1.19.2 mod's own sprite animation class: until 1.19.2 {@code TextureAtlasSprite.AnimatedTexture} was the sprite's ticking
 * part, built with {@code (sprite, frames, frameRowSize, interpolationData)}, and a class overrode {@code tick()} and {@code uploadFirstFrame()} to animate
 * the sprite its own way (a scrolling texture writing its next region at each tick). 1.19.3 moved the animation into {@code SpriteContents} and ticks it
 * through a ticker; such a class extends this one instead ({@code OldSprite1192Pass}), and the sprite it belongs to (a {@link LegacyAtlasSprite1192}) hands
 * the atlas a ticker that calls its {@code tick()}.
 */
public class LegacyAnimatedTexture1192 extends SpriteContents.AnimatedTexture {
    /** 1.19.2's constructor; the interpolation data (1.18.2/1.19.2 type, mapped per chain) only says whether frames are interpolated. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    protected LegacyAnimatedTexture1192(TextureAtlasSprite sprite, List<?> frames, int frameRowSize, Object interpolation) {
        sprite.contents().super(frames == null ? List.of() : (List) frames, Math.max(1, frameRowSize), interpolation != null);
    }

    /** 1.19.2's {@code tick()}: one animation tick, the atlas bound (called by the sprite's ticker). */
    public void tick() {}

    /** 1.19.2's {@code uploadFirstFrame()}. */
    public void uploadFirstFrame() {}

    /** 1.19.2's {@code close()}. */
    public void close() {}
}
