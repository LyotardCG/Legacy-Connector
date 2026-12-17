package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

/**
 * The {@code enqueueWork} rewrite matches every NeoForge-side receiver: one that is not a lifecycle event (a packet context) must get its own
 * method, unchanged.
 */
class EnqueueWork1201Test {
    public static final class Context {
        int runnables;
        int suppliers;

        public CompletableFuture<Void> enqueueWork(Runnable work) {
            runnables++;
            work.run();
            return CompletableFuture.completedFuture(null);
        }

        public <T> CompletableFuture<T> enqueueWork(Supplier<T> work) {
            suppliers++;
            return CompletableFuture.completedFuture(work.get());
        }
    }

    @Test
    void otherReceiversKeepTheirOwnMethod() {
        Context context = new Context();
        int[] ran = {0};
        ForgeApiTail1201.enqueueWork(context, (Runnable) () -> ran[0]++).join();
        Object result = ForgeApiTail1201.enqueueWork(context, (Supplier<String>) () -> "done").join();
        assertEquals(1, ran[0]);
        assertEquals(1, context.runnables);
        assertEquals(1, context.suppliers);
        assertSame("done", result);
    }
}
