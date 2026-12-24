package org.kylepitcock.legacyconnector.core.client;

import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * --- ATM8 client gaps
 * Vertices written to a vertex builder that the shared buffer source already ended. Up to 1.20.1 the immediate buffer source had ONE builder for every
 * render type without a buffer of its own: asking it for another type drew the current batch and began the next on the same builder, so a model that
 * kept the consumer it was handed after asking the source for another type (an armor model drawing its visor with a second render type) went on writing
 * into the next batch. 1.21.1 begins a new builder per batch and the ended one throws "Not building!" (pack client run 42 crashed in an armor layer).
 * The buffer source now links an ended builder to the one that followed it ({@code BufferSourceSuccessorMixin}); a write to an ended builder goes to the
 * builder still building at the end of that chain ({@code BufferBuilderStaleForwardMixin}), as 1.20.1 code saw it. Nothing changes for a builder that is
 * building, nor for one without a successor (it still throws).
 * --- END ATM8 client gaps
 */
public final class StaleBuilders {
    private StaleBuilders() {}

    /** Link a builder keeps to the builder that the buffer source began after ending it. */
    public interface Link {
        Object legacyconnector$successor();

        void legacyconnector$setSuccessor(Object next);
    }

    /** Successor hops followed at most (each hop is one ended batch of the same frame). */
    static final int MAX_HOPS = 64;

    /**
     * The builder an ended builder's writes go to: the first one along the successor chain that is still building, or null (no successor, a cycle, or
     * every successor ended too: the write throws as before).
     */
    public static <T> T live(T ended, UnaryOperator<T> successor, Predicate<T> building) {
        T at = ended;
        for (int i = 0; i < MAX_HOPS && at != null; i++) {
            at = successor.apply(at);
            if (at == ended) return null;
            if (at != null && building.test(at)) return at;
        }
        return null;
    }

    /**
     * The builder a write made on {@code self} goes to: {@code self} while it builds, else the live builder that followed it ({@link #live}), else
     * {@code self} again (the write fails or is dropped there as before). For writes a mixin forwards from inside the method itself (NeoForge's
     * {@code misc(element, data)}, which the layer adds to the game's builder).
     */
    public static <T> T target(T self, UnaryOperator<T> successor, Predicate<T> building) {
        if (building.test(self)) return self;
        T live = live(self, successor, building);
        return live != null ? live : self;
    }
}
