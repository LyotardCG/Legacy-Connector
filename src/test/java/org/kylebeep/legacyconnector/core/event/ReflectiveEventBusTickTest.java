package org.kylebeep.legacyconnector.core.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.LegacyModLocks;

/**
 * A mod's tick handlers do not run while its chunk provider populates a chunk: a mod that registers a building's storage first and links the first
 * chest to it later lost the storage to its own tick in between. They run afterwards, all of them and in order.
 */
class ReflectiveEventBusTickTest {
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    private @interface Subscribe {}

    private record Tick(int number) {}

    private static final class Handler {
        final List<Integer> seen = new ArrayList<>();

        @Subscribe
        private void onTick(Tick tick) {
            seen.add(tick.number());
        }
    }

    private static final ReflectiveEventBus.Adapter ADAPTER = new ReflectiveEventBus.Adapter() {
        @Override
        public Class<? extends Annotation> subscribeAnnotation() {
            return Subscribe.class;
        }

        @Override
        public Class<?> eventBaseClass() {
            return Tick.class;
        }

        @Override
        public int priority(Annotation subscribe) {
            return 0;
        }

        @Override
        public boolean receiveCanceled(Annotation subscribe) {
            return false;
        }

        @Override
        public boolean isCanceled(Object event) {
            return false;
        }
    };

    /** A worker that populates a chunk until {@link #done} is counted down. */
    private static final class Populating {
        final CountDownLatch done = new CountDownLatch(1);
        final Thread worker;

        Populating(Object provider) throws InterruptedException {
            var started = new CountDownLatch(1);
            worker = new Thread(() -> LegacyModLocks.population(provider, null, 0, 0, () -> {
                started.countDown();
                try {
                    done.await(10, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }));
            worker.start();
            assertTrue(started.await(5, TimeUnit.SECONDS));
        }

        void finish() throws InterruptedException {
            done.countDown();
            worker.join(5000);
        }
    }

    @Test
    void ticksWaitForTheChunkAndKeepTheirOrder() throws InterruptedException {
        var bus = new ReflectiveEventBus("test-ticks", ADAPTER);
        var handler = new Handler();
        bus.register(handler);
        bus.postTick(new Tick(1));
        assertEquals(List.of(1), handler.seen);

        var chunk = new Populating(this);
        bus.postTick(new Tick(2));
        bus.postTick(new Tick(3));
        assertEquals(List.of(1), handler.seen);
        bus.post(new Tick(100)); // another event is not held up
        assertEquals(List.of(1, 100), handler.seen);
        chunk.finish();
        bus.postTick(new Tick(4));
        assertEquals(List.of(1, 100, 2, 3, 4), handler.seen);
    }

    @Test
    void aLongWaitEndsWithTheChunk() throws InterruptedException {
        var bus = new ReflectiveEventBus("test-ticks-long", ADAPTER);
        var handler = new Handler();
        bus.register(handler);
        var chunk = new Populating(this);
        bus.postTick(new Tick(1));
        Thread.sleep(300);
        var release = new Thread(() -> {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            chunk.done.countDown();
        });
        release.start();
        bus.postTick(new Tick(2)); // stands in line now
        assertEquals(List.of(1, 2), handler.seen);
        release.join();
        chunk.finish();
        ReflectiveEventBus.dropWaitingTicks();
    }
}
