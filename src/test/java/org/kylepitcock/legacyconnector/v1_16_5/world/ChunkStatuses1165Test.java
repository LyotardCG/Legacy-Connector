package org.kylepitcock.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.datafixers.util.Either;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.world.level.chunk.status.ChunkPyramid;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkType;
import net.minecraft.world.level.levelgen.Heightmap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * 1.16 chunk statuses mods build (ChunkStatuses1165): a status written to a vanilla field under its own name replaces that status (its tasks are
 * recorded and run in its place, results mapped from 1.16's), anything else stays inert.
 */
class ChunkStatuses1165Test {
    private static final ChunkResult<String> UNLOADED = ChunkResult.error("unloaded");

    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @AfterEach
    void clear() {
        ChunkStatuses1165.clearReplacements();
    }

    private static EnumSet<Heightmap.Types> postFeatures() {
        return EnumSet.of(Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.WORLD_SURFACE, Heightmap.Types.MOTION_BLOCKING, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES);
    }

    @Test
    void aModStatusKeepsItsNameAndParentAndStaysOutOfTheStatusList() {
        int vanillaStatuses = ChunkStatus.getStatusList().size();
        ChunkStatus status = ChunkStatuses1165.create("full", ChunkStatus.SPAWN, 0, postFeatures(), ChunkType.LEVELCHUNK,
                (s, level, generator, templates, light, toFull, neighbours, chunk) -> null, (s, level, templates, light, toFull, chunk) -> null);
        assertInstanceOf(ChunkStatuses1165.LegacyChunkStatus.class, status);
        assertEquals("full", status.getName());
        assertSame(ChunkStatus.SPAWN, status.getParent());
        assertEquals(ChunkStatus.SPAWN.getIndex() + 1, status.getIndex());
        assertEquals(ChunkType.LEVELCHUNK, status.getChunkType());
        assertTrue(status.heightmapsAfter().contains(Heightmap.Types.MOTION_BLOCKING));
        assertEquals(vanillaStatuses, ChunkStatus.getStatusList().size());
        assertSame(ChunkStatus.FULL, ChunkStatus.byName("full"));
        assertFalse(ChunkPyramid.GENERATION_PYRAMID.steps().stream().anyMatch(step -> step.targetStatus() == status));
        assertFalse(ChunkStatuses1165.active(), "built, not written: nothing replaced (1.16's pipeline was FULL and its parents)");
    }

    @Test
    void aStatusWrittenUnderItsOwnNameReplacesThatStatus() {
        ChunkStatus replacement = ChunkStatuses1165.create("full", ChunkStatus.SPAWN, 0, postFeatures(), ChunkType.LEVELCHUNK,
                (s, level, generator, templates, light, toFull, neighbours, chunk) -> toFull.apply(chunk), (s, level, templates, light, toFull, chunk) -> toFull.apply(chunk));
        ChunkStatuses1165.putFull(replacement);
        assertSame(replacement, ChunkStatuses1165.replacement(ChunkStatus.FULL));
        assertSame(ChunkStatus.FULL, ChunkStatus.FULL, "the field keeps vanilla's status");
        assertTrue(ChunkStatuses1165.active());
        assertNull(ChunkStatuses1165.replacement(ChunkStatus.SPAWN));
    }

    @Test
    void anythingElseWrittenToAVanillaFieldStaysInert() {
        ChunkStatus other = ChunkStatuses1165.register("replacement_full", ChunkStatus.SPAWN, 0, EnumSet.noneOf(Heightmap.Types.class),
                ChunkType.LEVELCHUNK, (s, level, generator, templates, light, toFull, neighbours, chunk) -> null);
        ChunkStatuses1165.putFull(other);
        ChunkStatuses1165.putHeightmaps(ChunkStatuses1165.create("heightmaps", ChunkStatus.SPAWN, 0, null, null, null, null));
        assertNull(ChunkStatuses1165.replacement(ChunkStatus.FULL));
        assertFalse(ChunkStatuses1165.active());
        assertTrue(ChunkStatuses1165.warned("field:FULL"));
        assertTrue(ChunkStatuses1165.warned("field:HEIGHTMAPS"), "1.21.1 has no HEIGHTMAPS status to replace");
    }

    @Test
    void aStatusInsertedAmongTheParentsStaysInert() {
        ChunkStatus inserted = ChunkStatuses1165.create("mod_pass", ChunkStatus.SPAWN, 0, null, ChunkType.PROTOCHUNK,
                (s, level, generator, templates, light, toFull, neighbours, chunk) -> null, null);
        ChunkStatus full = ChunkStatuses1165.create("full", inserted, 0, postFeatures(), ChunkType.LEVELCHUNK, null,
                (s, level, templates, light, toFull, chunk) -> toFull.apply(chunk));
        ChunkStatuses1165.putFull(full);
        assertSame(full, ChunkStatuses1165.replacement(ChunkStatus.FULL));
        assertTrue(ChunkStatuses1165.warned("status:mod_pass"));
    }

    @Test
    void theResultMapsFrom116() throws Exception {
        CompletableFuture<ChunkResult<String>> vanilla = CompletableFuture.completedFuture(ChunkResult.of("chunk"));
        // the task runs vanilla's step through the continuation: its result
        assertEquals("chunk", ChunkStatuses1165.<String>bridge("full", next -> next.apply(null), () -> vanilla, UNLOADED).get().orElse(null));
        // the task vetoes (Create's marked chunk): 1.16's UNLOADED_CHUNK_FUTURE reads as 1.21.1's, a ChunkResult error
        AtomicInteger vanillaRuns = new AtomicInteger();
        ChunkResult<String> vetoed = ChunkStatuses1165.<String>bridge("full", next -> CompletableFuture.completedFuture(UNLOADED),
                () -> { vanillaRuns.incrementAndGet(); return vanilla; }, UNLOADED).get();
        assertFalse(vetoed.isSuccess());
        assertEquals(0, vanillaRuns.get(), "a vetoed chunk does not run the status");
        // Either.right: unloaded
        assertFalse(ChunkStatuses1165.<String>bridge("full", next -> CompletableFuture.completedFuture(Either.right("failure")), () -> vanilla, UNLOADED)
                .get().isSuccess());
        // a task that throws, or answers null, runs vanilla's step
        assertEquals("chunk", ChunkStatuses1165.<String>bridge("full", next -> { throw new IllegalStateException("mod bug"); }, () -> vanilla, UNLOADED)
                .get().orElse(null));
        assertEquals("chunk", ChunkStatuses1165.<String>bridge("full", next -> null, () -> vanilla, UNLOADED).get().orElse(null));
        // a chunk the task answered without running the status: vanilla's step still runs (the holder must record it)
        assertEquals("chunk", ChunkStatuses1165.<String>bridge("full", next -> CompletableFuture.completedFuture(Either.left("own")), () -> vanilla, UNLOADED)
                .get().orElse(null));
    }

    /** A vetoed status fails the holder's pending futures from that status up (getChunk would wait on them forever), and clears them. */
    @Test
    void aVetoFailsAndClearsThePendingFutures() {
        var futures = new java.util.concurrent.atomic.AtomicReferenceArray<CompletableFuture<ChunkResult<String>>>(4);
        CompletableFuture<ChunkResult<String>> below = new CompletableFuture<>();
        CompletableFuture<ChunkResult<String>> vetoed = new CompletableFuture<>();
        CompletableFuture<ChunkResult<String>> done = CompletableFuture.completedFuture(ChunkResult.of("chunk"));
        futures.set(1, below);
        futures.set(2, vetoed);
        futures.set(3, done);
        ChunkStatuses1165.failPending(futures, 2, UNLOADED);
        assertTrue(vetoed.isDone());
        assertFalse(vetoed.join().isSuccess(), "the waiter sees the chunk unloaded");
        assertNull(futures.get(2), "cleared: a later request schedules the status again");
        assertSame(done, futures.get(3), "a future completed with a chunk is left alone");
        assertFalse(below.isDone(), "statuses below the vetoed one keep waiting");
        assertSame(below, futures.get(1));
    }

    @Test
    void manyThreadsRunTasksAtOnce() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        ExecutorService later = Executors.newFixedThreadPool(4);
        try {
            AtomicInteger vanillaRuns = new AtomicInteger();
            List<Future<ChunkResult<String>>> results = new ArrayList<>();
            for (int i = 0; i < 400; i++) {
                int n = i;
                results.add(pool.submit(() -> ChunkStatuses1165.<String>bridge("full",
                        // even chunks continue on another thread (C2ME-style), every fifth is vetoed
                        next -> n % 5 == 0 ? CompletableFuture.completedFuture(UNLOADED)
                                : n % 2 == 0 ? CompletableFuture.supplyAsync(() -> next.apply(null), later).thenCompose(f -> f) : next.apply(null),
                        () -> { vanillaRuns.incrementAndGet(); return CompletableFuture.completedFuture(ChunkResult.of("c" + n)); }, UNLOADED)
                        .get(10, TimeUnit.SECONDS)));
            }
            int loaded = 0;
            for (int i = 0; i < results.size(); i++) {
                ChunkResult<String> r = results.get(i).get(10, TimeUnit.SECONDS);
                if (i % 5 == 0) {
                    assertFalse(r.isSuccess());
                } else {
                    assertEquals("c" + i, r.orElse(null));
                    loaded++;
                }
            }
            assertEquals(loaded, vanillaRuns.get(), "vanilla's step ran once per continued chunk, never for a vetoed one");
        } finally {
            pool.shutdownNow();
            later.shutdownNow();
        }
    }
}
