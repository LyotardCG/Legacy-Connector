package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.server.packs.resources.ResourceManager;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyTextureFilters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers which textures ask for a linear filter in their .mcmeta, for legacy draws (see {@link LegacyTextureFilters#file}). */
@Mixin(SimpleTexture.class)
public abstract class SimpleTextureFileFilterMixin {
    @Inject(method = "load", at = @At("HEAD"))
    private void legacyconnector$forgetFileFilter(ResourceManager resources, CallbackInfo ci) {
        LegacyTextureFilters.file((SimpleTexture) (Object) this, false);
    }

    @WrapOperation(method = "load", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/resources/metadata/texture/TextureMetadataSection;isBlur()Z"))
    private boolean legacyconnector$rememberFileFilter(TextureMetadataSection section, Operation<Boolean> original) {
        boolean blur = original.call(section);
        LegacyTextureFilters.file((SimpleTexture) (Object) this, blur);
        return blur;
    }
}
