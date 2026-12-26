package org.kylebeep.legacyconnector.mixin;

import com.google.common.collect.BiMap;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.renderer.texture.atlas.SpriteSources;
import net.minecraft.resources.ResourceLocation;
import org.kylebeep.legacyconnector.core.client.SpriteSourceTypes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(SpriteSources.class)
public abstract class SpriteSourcesMixin implements SpriteSourceTypes {
    @Shadow
    @Final
    private static BiMap<ResourceLocation, SpriteSourceType> TYPES;

    @Override
    public void legacyconnector$add(ResourceLocation id, SpriteSourceType type) {
        TYPES.put(id, type);
    }
}
