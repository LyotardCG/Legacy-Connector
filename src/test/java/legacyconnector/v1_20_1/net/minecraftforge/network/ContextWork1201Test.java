package legacyconnector.v1_20_1.net.minecraftforge.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.junit.jupiter.api.Test;

/** What work given to a message's context throws stays in the returned future, as with Forge 1.20.1's {@code supplyAsync} on the event loop. */
class ContextWork1201Test {
    /** NeoForge's context on the main thread: it runs the work inside the call and lets an exception out. */
    private static NetworkEvent.Context onMainThread() {
        return new NetworkEvent.Context((IPayloadContext) java.lang.reflect.Proxy.newProxyInstance(ContextWork1201Test.class.getClassLoader(),
                new Class<?>[] {IPayloadContext.class}, (p, m, a) -> switch (m.getName()) {
                    case "flow" -> PacketFlow.CLIENTBOUND;
                    case "protocol" -> ConnectionProtocol.PLAY;
                    case "enqueueWork" -> {
                        if (a[0] instanceof Runnable r) {
                            r.run();
                            yield CompletableFuture.completedFuture(null);
                        }
                        yield CompletableFuture.completedFuture(((Supplier<?>) a[0]).get());
                    }
                    case "toString" -> "context";
                    default -> throw new UnsupportedOperationException(m.getName());
                }));
    }

    @Test
    void aFailureOfTheWorkStaysInTheFuture() {
        NullPointerException failure = new NullPointerException("the entity is not known on this side");
        CompletableFuture<Void> work = onMainThread().enqueueWork((Runnable) () -> {
            throw failure;
        });
        assertTrue(work.isCompletedExceptionally());
        assertSame(failure, assertThrows(CompletionException.class, work::join).getCause());
        AtomicReference<Throwable> seen = new AtomicReference<>();
        work.whenComplete((v, e) -> seen.set(e));
        assertSame(failure, seen.get().getCause(), "a listener gets what supplyAsync gave it");
    }

    @Test
    void aFailureOfASupplierStaysInTheFuture() {
        IllegalStateException failure = new IllegalStateException("no");
        CompletableFuture<Integer> work = onMainThread().enqueueWork((Supplier<Integer>) () -> {
            throw failure;
        });
        assertSame(failure, assertThrows(CompletionException.class, work::join).getCause());
    }

    @Test
    void workThatEndsWellIsDoneInsideTheCallAndOnce() {
        List<String> order = new ArrayList<>();
        CompletableFuture<Void> work = onMainThread().enqueueWork((Runnable) () -> order.add("work"));
        order.add("after");
        assertEquals(List.of("work", "after"), order);
        assertTrue(work.isDone());
        assertFalse(work.isCompletedExceptionally());
        assertEquals(5, onMainThread().enqueueWork((Supplier<Integer>) () -> 5).join());
    }
}
