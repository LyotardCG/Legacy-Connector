package org.kylebeep.legacyconnector.core.client;

import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.resources.ResourceLocation;

/** The game's table of sprite source types, open for one more ({@code mixin/SpriteSourcesMixin}): Forge 1.20.1 has no event for it. */
public interface SpriteSourceTypes {
    void legacyconnector$add(ResourceLocation id, SpriteSourceType type);
}
