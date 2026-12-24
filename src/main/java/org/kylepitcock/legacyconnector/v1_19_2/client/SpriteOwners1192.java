package org.kylepitcock.legacyconnector.v1_19_2.client;

import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * The sprite that holds a {@link SpriteContents}. Up to 1.19.2 a sprite's animation classes ({@code TextureAtlasSprite.AnimatedTexture},
 * {@code InterpolationData}) were inner classes of the sprite; 1.19.3 moved them into {@code SpriteContents}, so their outer instance is the contents.
 * A legacy mixin of those classes that reads the outer sprite reads the contents' outer field and asks here (the loader rewrites the read,
 * {@code Mixin1201.rerouteOuterShadow}). Filled when a sprite is made ({@code TextureAtlasSpriteOwner1192Mixin}); weak both ways, so a reloaded atlas
 * leaves nothing behind. Null for contents no sprite holds yet.
 */
public final class SpriteOwners1192 {
    private static final Map<SpriteContents, WeakReference<TextureAtlasSprite>> OWNERS = Collections.synchronizedMap(new WeakHashMap<>());

    private SpriteOwners1192() {}

    public static void made(SpriteContents contents, TextureAtlasSprite sprite) {
        if (contents != null) OWNERS.put(contents, new WeakReference<>(sprite));
    }

    /** The 1.19.2 {@code AnimatedTexture.uploadFirstFrame()}: uploads the first frame at the origin of the sprite holding the contents (none: nothing). */
    public static void uploadFirstFrame(SpriteContents contents) {
        TextureAtlasSprite sprite = sprite(contents);
        if (sprite != null) sprite.uploadFirstFrame();
    }

    public static TextureAtlasSprite sprite(SpriteContents contents) {
        WeakReference<TextureAtlasSprite> r = contents == null ? null : OWNERS.get(contents);
        return r == null ? null : r.get();
    }
}
