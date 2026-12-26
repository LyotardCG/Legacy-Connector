package org.kylebeep.legacyconnector.fabric.v1_19_2;

import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

/** {@code ClientSpriteRegistryCallback.Registry}. */
public class LegacySpriteRegistry {
    private final Map<ResourceLocation, TextureAtlasSprite> sprites;
    private final Consumer<ResourceLocation> names;

    public LegacySpriteRegistry(Map<ResourceLocation, TextureAtlasSprite> sprites, Consumer<ResourceLocation> names) {
        this.sprites = sprites;
        this.names = names;
    }

    public void register(ResourceLocation name) {
        names.accept(name);
    }

    /** A sprite object of the mod: 1.21.1's atlas makes its sprites itself, so the texture of that name is stitched in its place. */
    public void register(TextureAtlasSprite sprite) {
        sprites.put(sprite.contents().name(), sprite);
        names.accept(sprite.contents().name());
    }
}
