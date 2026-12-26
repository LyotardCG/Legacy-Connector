package org.kylebeep.legacyconnector.v1_19_2.client;

import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/** {@code sprite instanceof MissingTextureAtlasSprite} of 1.14 to 1.19.2 mods (loader {@code CollapsedTypeTests1201}): the missing texture is an ordinary sprite since 1.19.3. */
public final class MissingSprites1192 {
    private MissingSprites1192() {}

    public static boolean isMissing(Object sprite) {
        return sprite instanceof TextureAtlasSprite s && s.contents() != null && MissingTextureAtlasSprite.getLocation().equals(s.contents().name());
    }
}
