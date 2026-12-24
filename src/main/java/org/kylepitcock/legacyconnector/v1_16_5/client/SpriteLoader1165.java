package org.kylepitcock.legacyconnector.v1_16_5.client;

/**
 * 1.16's {@code Stitcher.ISpriteLoader} (Mojang: {@code Stitcher.SpriteLoader}): told each stitched sprite's info with the atlas size and the sprite's
 * place. 1.19.3's interface of that name takes the entry and the place only, so a 1.16 stitcher callback is this interface, and
 * {@link Atlases1165#gatherSprites} hands it the atlas size the stitcher reached.
 */
@FunctionalInterface
public interface SpriteLoader1165 {
    void load(SpriteInfo1165 info, int atlasWidth, int atlasHeight, int x, int y);
}
