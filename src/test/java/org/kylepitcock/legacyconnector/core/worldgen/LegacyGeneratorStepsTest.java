package org.kylepitcock.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/** A legacy generator step that throws still completes, so the chunk finishes instead of freezing the server; anything else stays as it was. */
class LegacyGeneratorStepsTest {
    private static final Object GENERATOR = new Object();
    private static final Object CHUNK = new Object();
    private static final Function<Throwable, String> LEGACY = e -> "oldmod";
    private static final Function<Throwable, String> NOT_LEGACY = e -> null;

    @Test
    void aThrowingLegacyStepStillCompletesTheFuture() throws Exception {
        CompletableFuture<Object> thrown = LegacyGeneratorSteps.future(GENERATOR, "fillFromNoise", CHUNK, () -> {
            throw new IllegalStateException("broken generator");
        }, LEGACY);
        assertSame(CHUNK, thrown.get(1, TimeUnit.SECONDS));

        // a step that fails later, on a worker thread
        CompletableFuture<Object> later = new CompletableFuture<>();
        CompletableFuture<Object> guarded = LegacyGeneratorSteps.future(GENERATOR, "createBiomes", CHUNK, () -> later, LEGACY);
        later.completeExceptionally(new AbstractMethodError("spawnOriginalMobs"));
        assertSame(CHUNK, guarded.get(1, TimeUnit.SECONDS));

        // a step that works answers its own result
        Object other = new Object();
        assertSame(other, LegacyGeneratorSteps.future(GENERATOR, "fillFromNoise", CHUNK, () -> CompletableFuture.completedFuture(other), LEGACY)
                .get(1, TimeUnit.SECONDS));

        // a step in place
        LegacyGeneratorSteps.run(GENERATOR, "buildSurface", () -> {
            throw new NoSuchMethodError("old surface");
        }, LEGACY);
    }

    @Test
    void anythingElseStaysAsTheGameHasIt() {
        assertThrows(IllegalStateException.class, () -> LegacyGeneratorSteps.run(GENERATOR, "buildSurface", () -> {
            throw new IllegalStateException("vanilla");
        }, NOT_LEGACY));
        assertThrows(IllegalStateException.class, () -> LegacyGeneratorSteps.future(GENERATOR, "fillFromNoise", CHUNK, () -> {
            throw new IllegalStateException("vanilla");
        }, NOT_LEGACY));
        CompletableFuture<Object> later = new CompletableFuture<>();
        CompletableFuture<Object> passed = LegacyGeneratorSteps.future(GENERATOR, "fillFromNoise", CHUNK, () -> later, NOT_LEGACY);
        later.completeExceptionally(new IllegalStateException("vanilla"));
        ExecutionException e = assertThrows(ExecutionException.class, () -> passed.get(1, TimeUnit.SECONDS));
        assertTrue(e.getCause() instanceof IllegalStateException);
        assertEquals("vanilla", e.getCause().getMessage());
    }
}
