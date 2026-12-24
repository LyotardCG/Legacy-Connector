package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.WorldGenContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * 1.20.1's {@code ChunkStatus.generate(Executor, ServerLevel, ChunkGenerator, StructureTemplateManager, ThreadedLevelLightEngine, Function, List)}: the entry
 * every generation stage went through, which mods hooked at its head (libraries handing the seed and dimension to a biome source before it is sampled).
 * 1.21.1 has no such method; each stage is a static task of {@code ChunkStatusTasks} that gets a {@code WorldGenContext}. The layer puts the method back on
 * {@code ChunkStatus} ({@code ChunkStatusGenerateLegacy1201Mixin}, an {@code E} row, applied before the mods' mixins) and the tasks ask it first
 * ({@code ChunkStatusTasksLegacy1201Mixin}). The put-back does nothing of its own: the stage then runs as 1.21.1 runs it.
 */
public final class LegacyChunkStatus1201 {
    private LegacyChunkStatus1201() {
    }

    /** The put-back method, implemented on {@code ChunkStatus} by the layer's mixin. */
    public interface Generates {
        CompletableFuture<?> generate(Executor executor, ServerLevel level, ChunkGenerator generator, StructureTemplateManager templates,
                                      ThreadedLevelLightEngine light, Function<?, ?> function, List<?> chunks);
    }

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/ChunkStatus1201");
    private static final java.util.concurrent.atomic.AtomicInteger FAILURES = new java.util.concurrent.atomic.AtomicInteger();
    /** The one completed future the put-back answers with (no allocation per call). */
    public static final CompletableFuture<Object> DONE = CompletableFuture.completedFuture(null);

    /**
     * What a generation task asks first: the put-back of its stage, with the context's level, generator, templates and light engine. Does nothing (one
     * volatile read) unless a legacy 1.20.1 mod is loaded, and never throws into chunk generation (a failure is logged, the first few only).
     */
    public static void enter(ChunkStatus status, WorldGenContext context) {
        if (!org.kylepitcock.legacyconnector.v1_20_1.Forge1201Runtime.active()) return;
        try {
            if (status instanceof Generates g && context != null) {
                g.generate(Runnable::run, context.level(), context.generator(), context.structureManager(), context.lightEngine(), null, List.of());
            }
        } catch (Throwable t) {
            if (FAILURES.incrementAndGet() <= 3) LOG.warn("a mod's ChunkStatus.generate hook failed (chunk generation continues)", t);
        }
    }
}
