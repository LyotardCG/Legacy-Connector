package org.kylepitcock.legacyconnector.v1_19_2.migrate;

/**
 * Minecraft 1.19.2's {@code Stitcher.SpriteLoader}: told each stitched sprite's info with the atlas size and the sprite's place. 1.19.3's interface of
 * that name takes the entry and the place only, so a 1.19.2 callback is this interface and {@link Atlases1192#gatherSprites} hands it the atlas size the
 * stitcher reached.
 */
@FunctionalInterface
public interface LegacyStitcherLoader1192 {
    void load(LegacySpriteInfo1192 info, int atlasWidth, int atlasHeight, int x, int y);
}
