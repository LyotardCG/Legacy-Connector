package org.kylepitcock.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class GenerationTurnsTest {

    private static Thread waiter(Object key, int priority, List<Integer> order, CountDownLatch done) {
        Thread t = new Thread(() -> {
            try (var turn = GenerationTurns.turn(key, priority)) {
                order.add(priority);
            }
            done.countDown();
        });
        t.setDaemon(true);
        t.start();
        return t;
    }

    private static void awaitWaiting(Thread t) throws InterruptedException {
        for (int i = 0; i < 200 && t.getState() != Thread.State.TIMED_WAITING && t.getState() != Thread.State.WAITING; i++) Thread.sleep(5);
    }

    @Test
    void theNearestChunkGoesFirst() throws Exception {
        Object key = new Object();
        List<Integer> order = new CopyOnWriteArrayList<>();
        CountDownLatch done = new CountDownLatch(3);
        Thread far, mid, near;
        try (var held = GenerationTurns.turn(key, 0)) {
            far = waiter(key, 9, order, done);
            awaitWaiting(far);
            mid = waiter(key, 4, order, done);
            awaitWaiting(mid);
            near = waiter(key, 1, order, done);
            awaitWaiting(near);
        }
        assertTrue(done.await(5, TimeUnit.SECONDS));
        assertEquals(List.of(1, 4, 9), order);
    }

    @Test
    void turnsAreReentrant() {
        Object key = new Object();
        try (var outer = GenerationTurns.turn(key, 3); var inner = GenerationTurns.turn(key, 7)) {
            // a nested call on the same thread does not wait for itself
        }
        try (var again = GenerationTurns.turn(key, 1)) {
            // and the turn was given back
        }
    }

    @Test
    void aStalledTurnIsPassedAfterASecond() throws Exception {
        Object key = new Object();
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch taken = new CountDownLatch(1);
        Thread holder = new Thread(() -> {
            try (var turn = GenerationTurns.turn(key, 0)) {
                taken.countDown();
                release.await(); // a holder that never moves on (it waits on something the next caller holds)
            } catch (InterruptedException ignored) {
            }
        });
        holder.setDaemon(true);
        holder.start();
        assertTrue(taken.await(5, TimeUnit.SECONDS));
        long start = System.nanoTime();
        try (var turn = GenerationTurns.turn(key, 1)) {
            long waited = (System.nanoTime() - start) / 1_000_000L;
            assertTrue(waited >= 900 && waited < 3000, "waited " + waited + " ms");
        }
        release.countDown();
    }
}
