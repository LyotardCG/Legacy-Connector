package org.kylebeep.legacyconnector.mixin;

import java.util.Map;
import net.minecraft.client.resources.model.AtlasSet;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.profiling.ProfilerFiller;
import org.kylebeep.legacyconnector.client.FaintCutout;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The new sprites for {@link FaintCutout}, which asks for them while the baked models are handed to the mods. */
@Mixin(ModelManager.class)
public abstract class ModelManagerSpritesMixin {
    @Inject(method = "loadModels", at = @At("HEAD"))
    private void legacyconnector$sprites(ProfilerFiller profiler, Map<ResourceLocation, AtlasSet.StitchResult> atlases, ModelBakery bakery,
            CallbackInfoReturnable<?> cir) {
        FaintCutout.sprites = material -> {
            var atlas = atlases.get(material.atlasLocation());
            var sprite = atlas.getSprite(material.texture());
            return sprite != null ? sprite : atlas.missing();
        };
    }

    @Inject(method = "loadModels", at = @At("RETURN"))
    private void legacyconnector$forget(ProfilerFiller profiler, Map<ResourceLocation, AtlasSet.StitchResult> atlases, ModelBakery bakery,
            CallbackInfoReturnable<?> cir) {
        FaintCutout.sprites = null;
    }
}
