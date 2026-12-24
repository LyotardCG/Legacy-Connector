package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.datafixers.util.Either;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.level.ChunkResult;
import org.junit.jupiter.api.Test;

/** 1.20.1 code reads ChunkHolder's chunk futures as Either (left: the chunk); 1.21.1's hold ChunkResult (pack client run 38). */
class ChunkFutureEitherTest {
    @Test
    void aLoadedChunkIsLeftAndAFailureIsRight() {
        Either<String, Object> loaded = Round11Compat.asEither(CompletableFuture.completedFuture(ChunkResult.of("chunk"))).getNow(null);
        assertEquals("chunk", loaded.left().orElseThrow());
        Either<String, Object> failed = Round11Compat.asEither(CompletableFuture.completedFuture(ChunkResult.<String>error("unloaded"))).getNow(null);
        assertTrue(failed.left().isEmpty());
        assertTrue(failed.right().isPresent());
    }

    @Test
    void aPendingFutureAnswersTheCallersDefault() {
        CompletableFuture<ChunkResult<String>> pending = new CompletableFuture<>();
        Either<String, Object> fallback = Either.right("default");
        CompletableFuture<Either<String, Object>> mapped = Round11Compat.asEither(pending);
        assertSame(fallback, mapped.getNow(fallback));
        pending.complete(ChunkResult.of("later"));
        assertEquals("later", mapped.getNow(fallback).left().orElseThrow());
    }

    /** The ServerChunkCache.getChunkFuture row: the helper takes the receiver first and calls the public 1.21.1 method of the same shape (run 40). */
    @Test
    void theChunkCacheFutureHelperLinks() throws Exception {
        Class<?>[] args = {int.class, int.class, net.minecraft.world.level.chunk.status.ChunkStatus.class, boolean.class};
        var host = net.minecraft.server.level.ServerChunkCache.class.getMethod("getChunkFuture", args);
        assertEquals(CompletableFuture.class, host.getReturnType());
        var helper = Round11Compat.class.getMethod("chunkCacheFuture", net.minecraft.server.level.ServerChunkCache.class, int.class, int.class,
                net.minecraft.world.level.chunk.status.ChunkStatus.class, boolean.class);
        assertTrue(java.lang.reflect.Modifier.isStatic(helper.getModifiers()));
        assertEquals(CompletableFuture.class, helper.getReturnType());
    }
}
