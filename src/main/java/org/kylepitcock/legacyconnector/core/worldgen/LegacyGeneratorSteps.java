package org.kylepitcock.legacyconnector.core.worldgen;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.function.Supplier;
import org.kylepitcock.legacyconnector.core.problems.LegacyProblems;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The never-throw guard around the steps of chunk generation ({@code ChunkStatusTasksLegacyGuardMixin}): structure starts and references, biomes,
 * noise, surface, carvers, features and the first mobs. An exception that escapes a step leaves the chunk's future unfinished, and 1.21.1 then waits
 * for that chunk for ever: the server freezes on the teleport or the walk that needs it, with every worker idle. When the generator belongs to a
 * hosted legacy mod, or the exception comes from a hosted legacy mod's code, the step ends with what it produced and the chunk goes on (logged with
 * its stack the first time per generator and step, then counted). Any other exception stays as the game has it.
 */
public final class LegacyGeneratorSteps {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/GeneratorGuard");
    private static final Map<String, AtomicLong> FAILURES = new ConcurrentHashMap<>();

    private LegacyGeneratorSteps() {}

    /** The hosted legacy mod a failure of {@code generator}'s step belongs to (the generator's own mod, else the mod whose code threw), or null. */
    static String legacyMod(Object generator, Throwable error) {
        if (LegacyFeatureGuard.isLegacy(generator)) return generator.getClass().getModule().getName();
        return LegacyFeatureGuard.legacyModIn(error);
    }

    /** Runs a step that changes the chunk in place. */
    public static void run(Object generator, String step, Runnable call) {
        run(generator, step, call, e -> legacyMod(generator, e));
    }

    static void run(Object generator, String step, Runnable call, Function<Throwable, String> mods) {
        try {
            call.run();
        } catch (VirtualMachineError e) {
            throw e;
        } catch (RuntimeException | LinkageError e) {
            String mod = mods.apply(e);
            if (mod == null) throw e;
            failed(mod, generator, step, e);
        }
    }

    /** Runs a step that answers a future of the chunk: a throw, or a future that fails, ends with {@code chunk}. */
    public static <T> CompletableFuture<T> future(Object generator, String step, T chunk, Supplier<CompletableFuture<T>> call) {
        return future(generator, step, chunk, call, e -> legacyMod(generator, e));
    }

    static <T> CompletableFuture<T> future(Object generator, String step, T chunk, Supplier<CompletableFuture<T>> call, Function<Throwable, String> mods) {
        CompletableFuture<T> started;
        try {
            started = call.get();
        } catch (VirtualMachineError e) {
            throw e;
        } catch (RuntimeException | LinkageError e) {
            String mod = mods.apply(e);
            if (mod == null) throw e;
            failed(mod, generator, step, e);
            return CompletableFuture.completedFuture(chunk);
        }
        if (started == null) return CompletableFuture.completedFuture(chunk);
        return started.handle((done, error) -> {
            if (error == null) return done;
            Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
            String mod = cause instanceof VirtualMachineError ? null : mods.apply(cause);
            if (mod == null) throw error instanceof CompletionException c ? c : new CompletionException(cause);
            failed(mod, generator, step, cause);
            return chunk;
        });
    }

    private static void failed(String mod, Object generator, String step, Throwable error) {
        String type = generator == null ? "?" : generator.getClass().getName();
        long n = FAILURES.computeIfAbsent(type + " " + step, k -> new AtomicLong()).incrementAndGet();
        if (n == 1) {
            LOG.error("Legacy mod {}: the chunk step {} of generator {} threw; the chunk keeps what the step produced and generation goes on "
                    + "(logged once, counted after)", mod, step, type, error);
            try {
                LegacyProblems.record(LegacyProblems.Kind.RUNTIME_ERROR, mod, "chunk step " + step + " of " + type, String.valueOf(error));
            } catch (RuntimeException | LinkageError e) {
                // the report is best effort
            }
        } else if (Long.bitCount(n) == 1) {
            LOG.warn("Legacy mod {}: the chunk step {} of generator {} has thrown {} times ({})", mod, step, type, n, error);
        }
    }
}
