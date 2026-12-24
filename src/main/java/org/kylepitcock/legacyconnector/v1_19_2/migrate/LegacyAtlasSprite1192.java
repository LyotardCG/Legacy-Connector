package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceMetadata;

/**
 * The base of a Forge 1.19.2 mod's own sprite class, built by its sprite loader with 1.19.2's constructor
 * {@code (atlas, info, mipLevel, atlasWidth, atlasHeight, x, y, image)} (the loader pass {@code OldSprite1192Pass} moves such a class here). In 1.19.2 the
 * sprite owned its image and wrote it to the atlas in {@code upload(x, y, mipImages)}, which a class could override to make the image (a procedural
 * texture); 1.19.3 moved the image into {@code SpriteContents}. Here the image the loader was given becomes the contents, and each time the contents are
 * uploaded to the atlas (the first frame, each frame change of an animation) the class's {@code upload} runs on the contents' images first
 * ({@link #uploadImages}, called from {@code ForgeSpriteLoaders1201.uploading}), as 1.19.2 called it at each upload. The layer's own {@code upload} has
 * nothing more to write: the atlas uploads the contents right after.
 */
public class LegacyAtlasSprite1192 extends TextureAtlasSprite {
    private static final ResourceLocation NO_ATLAS = ResourceLocation.withDefaultNamespace("textures/atlas/blocks.png");

    /**
     * 1.19.2's image fields, which a class writes when it shows another sprite's images (a sprite type that wraps the sprite the atlas loaded and copies
     * its images, animation and position). The position fields ({@code u0}-{@code v1}) are the inherited ones; the images take effect in
     * {@link #adopt}.
     */
    protected NativeImage[] mainImage;
    protected SpriteContents.AnimatedTexture animatedTexture;

    protected LegacyAtlasSprite1192(TextureAtlas atlas, LegacySpriteInfo1192 info, int mipLevel, int atlasWidth, int atlasHeight, int x, int y,
            NativeImage image) {
        super(atlas == null ? NO_ATLAS : atlas.location(), new SpriteContents(info.name(), new FrameSize(info.width(), info.height()), image,
                ResourceMetadata.EMPTY), atlasWidth, atlasHeight, x, y);
    }

    /**
     * Called when this sprite takes the place of {@code original} in an atlas (a 1.19.2 mixin replaced it in {@code getLoadedSprites}): the images the
     * class wrote become this sprite's contents. When they are the original's own images (1.19.2's copy of another sprite), this sprite takes the
     * original's contents with their animation; otherwise the written images are uploaded for this sprite's frame.
     */
    public final void adopt(TextureAtlasSprite original) {
        // a sprite that animates itself from its own images (its class's animation writes them at each tick) keeps its own contents
        if (animatedTexture instanceof LegacyAnimatedTexture1192) return;
        if (mainImage == null || mainImage == contents().byMipLevel) return;
        if (original != null && mainImage == original.contents().byMipLevel) contents = original.contents();
        else contents().byMipLevel = mainImage;
    }

    /**
     * A read of 1.18.2-1.19.2's {@code sprite.animatedTexture} (1.19.3 moved the animation into the sprite's contents): the one a legacy sprite class
     * wrote, else the contents' own. A class that copies another sprite (its images and this) takes that sprite's contents in {@link #adopt}, so the copy
     * keeps animating with the original.
     */
    /** A read of 1.18.2-1.19.2's {@code sprite.mainImage}: the images a legacy sprite class wrote, else the contents' (1.19.3 moved them there). */
    public static NativeImage[] mainImage(TextureAtlasSprite sprite) {
        if (sprite instanceof LegacyAtlasSprite1192 legacy && legacy.mainImage != null) return legacy.mainImage;
        return sprite.contents().byMipLevel;
    }

    public static SpriteContents.AnimatedTexture animatedTexture(TextureAtlasSprite sprite) {
        if (sprite instanceof LegacyAtlasSprite1192 legacy && legacy.animatedTexture != null) return legacy.animatedTexture;
        return sprite.contents().animatedTexture;
    }

    /** Set while the atlas uploads the contents ({@link #uploadImages}): then {@link #upload} only lets the class write the images. */
    private boolean atlasUploading;
    private boolean firstFrame;

    /**
     * 1.19.2's upload of the sprite's images to the atlas: the region at pixel {@code (x, y)} of {@code images} (mip levels) goes to this sprite's place.
     * When the atlas uploads the contents ({@link #uploadImages}: a class that overrides this to make the image) there is nothing more to write; when the
     * class calls it itself (its own animation writing the next region) the region is written here.
     */
    protected void upload(int x, int y, NativeImage[] images) {
        if (atlasUploading || images == null) return;
        int levels = Math.min(images.length, contents().byMipLevel.length);
        for (int i = 0; i < levels; i++) {
            if (images[i] == null) continue;
            images[i].upload(i, getX() >> i, getY() >> i, x >> i, y >> i, contents().width() >> i, contents().height() >> i, levels > 1, false);
        }
    }

    /** The atlas uploads the contents' images (mip levels): the class's {@code upload} writes them first. */
    public final void uploadImages(int frameX, int frameY, NativeImage[] images) {
        atlasUploading = true;
        try {
            upload(frameX, frameY, images);
        } finally {
            atlasUploading = false;
        }
    }

    /** 1.19.2: a sprite with an animation of its class's own uploaded the animation's first frame. */
    @Override
    public void uploadFirstFrame() {
        if (animatedTexture instanceof LegacyAnimatedTexture1192 legacy && !firstFrame) {
            firstFrame = true;
            try {
                legacy.uploadFirstFrame();
            } finally {
                firstFrame = false;
            }
            return;
        }
        super.uploadFirstFrame();
    }

    /** The atlas ticks an animation of the class's own through its {@code tick()}, the atlas bound. */
    @Override
    public TextureAtlasSprite.Ticker createTicker() {
        if (animatedTexture instanceof LegacyAnimatedTexture1192 legacy) {
            return new TextureAtlasSprite.Ticker() {
                @Override
                public void tickAndUpload() {
                    legacy.tick();
                }

                @Override
                public void close() {
                    legacy.close();
                }
            };
        }
        return super.createTicker();
    }
}
