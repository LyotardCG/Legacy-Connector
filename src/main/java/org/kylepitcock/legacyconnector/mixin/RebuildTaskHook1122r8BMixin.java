package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.renderer.ChunkBufferBuilderPack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_12_2.client.CoremodSitesR8B1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Coremod hook sites (generic, {@code CoremodSitesR8B1122.POST_RENDER}, {@code UPLOAD}): 1.12.2 coremods see each compiled chunk layer before its buffer is
 * finished ({@code RenderChunk.postRenderBlocks}) and before it is uploaded ({@code ChunkRenderDispatcher.uploadChunk}), and add geometry to it. 1.20.1's
 * rebuild task does both: {@code doTask} asks its chunk for its neighbours right before it compiles, and {@code compile} finishes each started layer. The
 * translucent layer is offered before its quads are sorted, so added geometry is sorted with them. With Sodium/Embeddium the vanilla task does not run and
 * nothing fires. A no-op without such a hook.
 */
@CoremodHook
@Mixin(targets = "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$RebuildTask")
public abstract class RebuildTaskHook1122r8BMixin {
    @WrapOperation(method = "doTask", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher$RenderChunk;hasAllNeighbors()Z"),
            require = 0)
    private boolean legacyconnector$coremodR8CompileSection(ChunkRenderDispatcher.RenderChunk section, Operation<Boolean> original) {
        boolean ready = original.call(section);
        if (ready && CoremodSitesR8B1122.COMPILE) CoremodSitesR8B1122.compileStarts(section);
        return ready;
    }

    /** The compile takes the buffer of the layer it works on next. */
    @WrapOperation(method = "compile", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ChunkBufferBuilderPack;builder(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/BufferBuilder;"),
            require = 0)
    private BufferBuilder legacyconnector$coremodR8LayerType(ChunkBufferBuilderPack pack, RenderType type, Operation<BufferBuilder> original) {
        if (CoremodSitesR8B1122.COMPILE) CoremodSitesR8B1122.layerType(type);
        return original.call(pack, type);
    }

    @WrapOperation(method = "compile", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/BufferBuilder;setQuadSorting(Lcom/mojang/blaze3d/vertex/VertexSorting;)V"), require = 0)
    private void legacyconnector$coremodR8TranslucentBuilt(BufferBuilder builder, VertexSorting sorting, Operation<Void> original) {
        if (CoremodSitesR8B1122.COMPILE) CoremodSitesR8B1122.layerBuilt(builder);
        original.call(builder, sorting);
    }

    @WrapOperation(method = "compile", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/BufferBuilder;endOrDiscardIfEmpty()Lcom/mojang/blaze3d/vertex/BufferBuilder$RenderedBuffer;"), require = 0)
    private BufferBuilder.RenderedBuffer legacyconnector$coremodR8LayerBuilt(BufferBuilder builder, Operation<BufferBuilder.RenderedBuffer> original,
            @Local(argsOnly = true) ChunkBufferBuilderPack pack) {
        if (CoremodSitesR8B1122.COMPILE && (builder != pack.builder(RenderType.translucent()) || builder.isCurrentBatchEmpty())) {
            CoremodSitesR8B1122.layerBuilt(builder);
        }
        return original.call(builder);
    }

    @Inject(method = "compile", at = @At("RETURN"), require = 0)
    private void legacyconnector$coremodR8Compile(CallbackInfoReturnable<?> cir) {
        if (CoremodSitesR8B1122.COMPILE) CoremodSitesR8B1122.compileEnds(true);
    }
}
