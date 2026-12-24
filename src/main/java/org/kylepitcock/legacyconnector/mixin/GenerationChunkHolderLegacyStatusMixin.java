package org.kylepitcock.legacyconnector.mixin;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.GeneratingChunkMap;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkStep;
import org.kylepitcock.legacyconnector.v1_16_5.world.ChunkStatuses1165;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A chunk status a 1.16 mod replaced ({@code ChunkStatus.FULL = new ChunkStatus("full", ...)}) runs the mod's generation or loading task in place of
 * vanilla's step: 1.21.1 has no native hook for a status's task (the pyramids are fixed). With no replacement this is one volatile read.
 * See {@link ChunkStatuses1165#apply}.
 */
@Mixin(GenerationChunkHolder.class)
public abstract class GenerationChunkHolderLegacyStatusMixin {
    @Shadow
    @Final
    private AtomicReference<ChunkStatus> startedWork;

    @Shadow
    @Final
    private java.util.concurrent.atomic.AtomicReferenceArray<CompletableFuture<ChunkResult<ChunkAccess>>> futures;

    @Shadow
    abstract CompletableFuture<ChunkResult<ChunkAccess>> applyStep(ChunkStep step, GeneratingChunkMap chunkMap, StaticCache2D<GenerationChunkHolder> cache);

    @Shadow
    private boolean isStatusDisallowed(ChunkStatus status) {
        throw new AssertionError();
    }

    @Inject(method = "applyStep", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$replacedStatus(ChunkStep step, GeneratingChunkMap chunkMap, StaticCache2D<GenerationChunkHolder> cache,
            CallbackInfoReturnable<CompletableFuture<ChunkResult<ChunkAccess>>> cir) {
        if (!ChunkStatuses1165.active()) return;
        ChunkStatus status = step.targetStatus();
        // 1.16 ran a status's task once, when the chunk moved to that status: vanilla's step starts that work only when the holder's started
        // work is the parent (its status bump). A repeat request for a status already started or reached, or one the ticket level disallows,
        // takes vanilla's answer (the shared future, or unloaded).
        if (status == ChunkStatus.EMPTY || this.startedWork.get() != status.getParent() || this.isStatusDisallowed(status)) return;
        CompletableFuture<ChunkResult<ChunkAccess>> replaced = ChunkStatuses1165.apply((GenerationChunkHolder) (Object) this, step,
                chunkMap instanceof ChunkMap map ? ((ChunkMapWorldGenContextAccess) map).legacyconnector$worldGenContext() : null, cache,
                () -> this.applyStep(step, chunkMap, cache));
        // an "unloaded" answer must reach those waiting on the holder's own futures, as vanilla's step would have completed them
        if (replaced != null) cir.setReturnValue(replaced.thenApply(result -> {
            if (!result.isSuccess()) ChunkStatuses1165.failPending(this.futures, status.getIndex(), GenerationChunkHolder.UNLOADED_CHUNK);
            return result;
        }));
    }
}
