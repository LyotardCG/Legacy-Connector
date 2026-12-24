package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Marks the atlas loader's own read of an atlas definition: only that read asks the generated pack's late atlas sprites, which post the legacy
 * stitch events (and wait for the mods' client setup on the first load). Other readers of {@code atlases/*.json} get the definition without
 * them ({@code GeneratedPack.LateAtlasDefinition}).
 */
@Mixin(SpriteResourceLoader.class)
public abstract class AtlasDefinitionReadMixin {
    @WrapMethod(method = "load(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/texture/atlas/SpriteResourceLoader;")
    private static SpriteResourceLoader legacyconnector$atlasLoaderRead(ResourceManager manager, ResourceLocation id, Operation<SpriteResourceLoader> original) {
        Boolean previous = org.kylepitcock.legacyconnector.core.pack.GeneratedPack.atlasLoaderReadStart();
        try {
            return original.call(manager, id);
        } finally {
            org.kylepitcock.legacyconnector.core.pack.GeneratedPack.atlasLoaderReadDone(previous);
        }
    }
}
