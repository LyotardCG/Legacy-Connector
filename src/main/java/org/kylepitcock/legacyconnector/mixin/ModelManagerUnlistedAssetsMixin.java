package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.resources.model.BlockStateModelLoader;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.kylepitcock.legacyconnector.v1_19_2.client.model.UnlistedAssets1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Blockstates and models a 1.18.2/1.19.2 pack answers by id but does not list are loaded by id, as then ({@link UnlistedAssets1192}). */
@Mixin(ModelManager.class)
public abstract class ModelManagerUnlistedAssetsMixin {
    @ModifyReturnValue(method = "loadBlockModels", at = @At("RETURN"), require = 0)
    private static CompletableFuture<Map<ResourceLocation, BlockModel>> legacyconnector$unlistedModels(
            CompletableFuture<Map<ResourceLocation, BlockModel>> models, ResourceManager resources, Executor executor) {
        return models.thenApply(listed -> UnlistedAssets1192.models(listed, resources));
    }

    @ModifyReturnValue(method = "loadBlockStates", at = @At("RETURN"), require = 0)
    private static CompletableFuture<Map<ResourceLocation, List<BlockStateModelLoader.LoadedJson>>> legacyconnector$unlistedBlockStates(
            CompletableFuture<Map<ResourceLocation, List<BlockStateModelLoader.LoadedJson>>> states, ResourceManager resources, Executor executor) {
        return states.thenApply(listed -> UnlistedAssets1192.blockStates(listed, resources));
    }
}
