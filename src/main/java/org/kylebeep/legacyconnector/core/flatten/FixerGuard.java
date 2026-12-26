package org.kylebeep.legacyconnector.core.flatten;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The layer's calls into the game's data fixers, which can hang for ever: {@code Type.rewrite} (DataFixerUpper 8) notes a rewrite as pending and never takes
 * the note back when the rewrite throws, so the next one that needs it waits for a result nobody makes. Trinkets 3.10 brings that about: its field in the
 * entity types of version 1460 makes every upgrade of an item from before the flattening throw. So a call runs on a thread of its own with a time limit, and
 * after the first that was abandoned or ran out of time the layer asks the fixers nothing more in this game and goes on without the upgrade.
 */
public final class FixerGuard {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Flattening");
    /** The first call builds the fixers' tables, which takes seconds on a slow machine. */
    static long limitMs = 60_000;
    private static volatile boolean unusable;

    private FixerGuard() {}

    /** {@code work}, or {@code instead} when the fixers cannot do it; what {@code work} throws for its data alone is thrown on. */
    public static <R> R run(String what, Supplier<R> work, Supplier<R> instead) {
        if (unusable) return instead.get();
        CompletableFuture<R> answer = new CompletableFuture<>();
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        Thread worker = new Thread(() -> {
            try {
                answer.complete(work.get());
            } catch (Throwable t) {
                answer.completeExceptionally(t);
            }
        }, "legacyconnector-data-fixers");
        worker.setDaemon(true);
        worker.setContextClassLoader(loader);
        worker.start();
        try {
            return answer.get(limitMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            StringBuilder at = new StringBuilder();
            for (StackTraceElement f : worker.getStackTrace()) at.append("\n    at ").append(f);
            giveUp(what, "no answer within " + limitMs / 1000 + " s" + at, null);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (!abandoned(cause)) {
                if (cause instanceof RuntimeException r) throw r;
                if (cause instanceof Error r) throw r;
                throw new IllegalStateException(cause);
            }
            giveUp(what, cause.toString(), cause);
        }
        return instead.get();
    }

    private static void giveUp(String what, String why, Throwable cause) {
        unusable = true;
        LOG.warn("Minecraft's data fixers cannot upgrade {}: {}. An installed mod probably changed their types; Legacy Connector does not ask them again in this game,"
                + " so old data keeps the names of its own version where the layer has none of its own", what, why, cause);
    }

    /** Whether the error left a rewrite pending behind it: it came out of {@code Type.rewrite}, not of data the finished rewrite was given. */
    static boolean abandoned(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            for (StackTraceElement f : t.getStackTrace()) {
                if (f.getMethodName().equals("rewrite") && f.getClassName().equals("com.mojang.datafixers.types.Type")) return true;
            }
        }
        return false;
    }

    /** Tests. */
    static void reset() {
        unusable = false;
    }
}
