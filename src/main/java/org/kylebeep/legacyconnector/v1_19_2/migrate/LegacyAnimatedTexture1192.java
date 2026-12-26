package org.kylebeep.legacyconnector.v1_19_2.migrate;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * The base of a Forge 1.18.2/1.19.2 mod's own sprite animation class: until 1.19.2 {@code TextureAtlasSprite.AnimatedTexture} was the sprite's ticking
 * part, built with {@code (sprite, frames, frameRowSize, interpolationData)}, and a class overrode {@code tick()} and {@code uploadFirstFrame()} to animate
 * the sprite its own way (a scrolling texture writing its next region at each tick), or {@code uploadFrame(index)} alone, and left the counting to the
 * base. 1.19.3 moved the animation into {@code SpriteContents} and ticks it through a ticker; such a class extends this one instead
 * ({@code OldSprite1192Pass}), and the sprite it belongs to (a {@link LegacyAtlasSprite1192}) hands the atlas a ticker that calls its {@code tick()}.
 * The methods are 1.18.2's and 1.19.2's (the same bodies), except that an animation without frames does nothing instead of throwing.
 */
public class LegacyAnimatedTexture1192 extends SpriteContents.AnimatedTexture {
    /** The frame shown and the ticks it has been shown: 1.19.2's fields (1.21.1 keeps them in the ticker). */
    public int frame;
    public int subFrame;
    private final TextureAtlasSprite sprite;
    private final int rowSize;
    private final Object interpolation;

    /** 1.19.2's constructor; the interpolation data is 1.19.2's class ({@link LegacyInterpolationData1192}) when the mod has one of its own. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    protected LegacyAnimatedTexture1192(TextureAtlasSprite sprite, List<?> frames, int frameRowSize, Object interpolation) {
        sprite.contents().super(frames == null ? List.of() : (List) frames, Math.max(1, frameRowSize), interpolation != null);
        this.sprite = sprite;
        this.rowSize = Math.max(1, frameRowSize);
        this.interpolation = interpolation;
    }

    /** 1.19.2's {@code tick()}: one animation tick, the atlas bound (called by the sprite's ticker). */
    public void tick() {
        if (frames.isEmpty()) return;
        int before = frame;
        int[] next = counted(frame, subFrame, frames.size(), i -> frames.get(i).time);
        frame = next[0];
        subFrame = next[1];
        if (subFrame == 0) {
            int index = frames.get(frame).index;
            if (frames.get(before).index != index) uploadFrame(index);
        } else if (interpolation != null) {
            if (!RenderSystem.isOnRenderThread()) RenderSystem.recordRenderCall(this::blend);
            else blend();
        }
    }

    /** The frame and the ticks within it one tick later; the ticks are 0 exactly when the next frame begins. */
    static int[] counted(int frame, int subFrame, int frames, IntUnaryOperator time) {
        return subFrame + 1 >= time.applyAsInt(frame) ? new int[] {(frame + 1) % frames, 0} : new int[] {frame, subFrame + 1};
    }

    private void blend() {
        if (interpolation instanceof LegacyInterpolationData1192 own) own.uploadInterpolatedFrame(this);
    }

    /** 1.19.2's {@code uploadFrame(index)}: that frame of the sprite's image goes to its place in the atlas. */
    protected void uploadFrame(int index) {
        SpriteContents contents = sprite.contents();
        if (sprite instanceof LegacyAtlasSprite1192 legacy) {
            legacy.upload(getFrameX(index) * contents.width(), getFrameY(index) * contents.height(), LegacyAtlasSprite1192.mainImage(legacy));
        }
    }

    /** The column of a frame in the image. */
    int getFrameX(int index) {
        return index % rowSize;
    }

    /** The row of a frame in the image. */
    int getFrameY(int index) {
        return index / rowSize;
    }

    /** 1.19.2's {@code uploadFirstFrame()}. */
    public void uploadFirstFrame() {
        if (!frames.isEmpty()) uploadFrame(frames.get(0).index);
    }

    /** 1.19.2's {@code close()}. */
    public void close() {
        if (interpolation instanceof LegacyInterpolationData1192 own) own.close();
    }

    /** A read of {@code animation.frame}. The game's own animations keep it in their ticker, which the animation does not know. */
    public static int frame(SpriteContents.AnimatedTexture animation) {
        return own(animation).frame;
    }

    /** A read of {@code animation.subFrame}. */
    public static int subFrame(SpriteContents.AnimatedTexture animation) {
        return own(animation).subFrame;
    }

    private static LegacyAnimatedTexture1192 own(SpriteContents.AnimatedTexture animation) {
        if (animation instanceof LegacyAnimatedTexture1192 own) return own;
        throw new IllegalStateException("1.21.1 keeps the frame a sprite's animation shows in its ticker, not in the animation");
    }
}
