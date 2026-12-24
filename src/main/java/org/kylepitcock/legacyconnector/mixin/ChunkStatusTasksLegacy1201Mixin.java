package org.kylepitcock.legacyconnector.mixin;

import java.util.concurrent.CompletableFuture;
import net.minecraft.util.StaticCache2D;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatusTasks;
import net.minecraft.world.level.chunk.status.ChunkStep;
import net.minecraft.world.level.chunk.status.WorldGenContext;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyChunkStatus1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Each generation stage asks its status's put-back {@code generate(...)} first, where 1.20.1's {@code ChunkStatus.generate} ran ({@link LegacyChunkStatus1201}). */
@Mixin(ChunkStatusTasks.class)
public abstract class ChunkStatusTasksLegacy1201Mixin {
    @Inject(method = {"generateStructureStarts", "generateStructureReferences", "generateBiomes", "generateNoise", "generateSurface", "generateCarvers",
            "generateFeatures", "initializeLight", "light", "generateSpawn"}, at = @At("HEAD"), require = 0)
    private static void legacyconnector$enterStage(WorldGenContext context, ChunkStep step, StaticCache2D<GenerationChunkHolder> cache, ChunkAccess chunk,
                                                   CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir) {
        LegacyChunkStatus1201.enter(step.targetStatus(), context);
    }
}
