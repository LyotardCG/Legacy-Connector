package org.kylebeep.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** An addon of 1.16 to 1.19 is constructed after the base mod it requires has finished its constructor; a dependency that never answers is passed over. */
class ConstructionOrder1201Test {
    @AfterEach
    void reset() {
        ConstructionOrder1201.reset();
    }

    @Test
    void anAddonWaitsForItsBaseModsConstructor() throws Exception {
        AtomicBoolean baseDone = new AtomicBoolean();
        Thread base = new Thread(() -> {
            try {
                Thread.sleep(300);
            } catch (InterruptedException e) {
                return;
            }
            baseDone.set(true);
            ConstructionOrder1201.constructed("base");
        });
        base.start();
        ConstructionOrder1201.await("addon", List.of("base"), 10_000);
        assertTrue(baseDone.get(), "the addon went on only after the base mod was constructed");
        base.join();
    }

    @Test
    void aBaseModConstructedEarlierDoesNotDelay() {
        ConstructionOrder1201.constructed("base");
        long start = System.nanoTime();
        ConstructionOrder1201.await("addon", List.of("base"), 10_000);
        assertTrue(System.nanoTime() - start < 1_000_000_000L);
    }

    @Test
    void aDependencyThatNeverAnswersIsPassedOver() {
        long start = System.nanoTime();
        ConstructionOrder1201.await("addon", List.of("silent"), 200);
        long ms = (System.nanoTime() - start) / 1_000_000;
        assertTrue(ms >= 150 && ms < 5_000, "waited " + ms + " ms");
    }

    /** More waiting addons than loading workers, queued before the base mod: another worker still constructs it. */
    @Test
    void waitingAddonsDoNotKeepTheBaseModFromBeingConstructed() throws Exception {
        ForkJoinPool pool = new ForkJoinPool(4);
        try {
            List<CompletableFuture<Void>> mods = new ArrayList<>();
            for (int i = 0; i < 16; i++) {
                String addon = "addon" + i;
                String needs = i < 4 ? "base" : "addon" + i / 4;   // addons of addons too
                mods.add(CompletableFuture.runAsync(() -> {
                    ConstructionOrder1201.await(addon, List.of(needs), 20_000);
                    ConstructionOrder1201.constructed(addon);
                }, pool));
            }
            mods.add(CompletableFuture.runAsync(() -> ConstructionOrder1201.constructed("base"), pool));
            CompletableFuture.allOf(mods.toArray(new CompletableFuture<?>[0])).get(10, TimeUnit.SECONDS);
            assertEquals(4, pool.getParallelism(), "the pool has its own size again");
        } finally {
            pool.shutdownNow();
        }
    }

    /** ATM7: a booster that requires its base mod and asks to be loaded before it; the mods ordered behind the base stood still for the whole time limit. */
    @Test
    void anAddonOrderedBeforeItsBaseModDoesNotWaitForIt() {
        java.util.Map<String, java.util.Collection<String>> waits = java.util.Map.of("booster", List.of("base"), "addon", List.of("base", "late"), "a", List.of("b"),
                "b", List.of("a"), "c", List.of("a"));
        java.util.Map<String, java.util.Collection<String>> fml = java.util.Map.of("base", List.of("booster"), "late", List.of("base"));
        java.util.function.Function<String, java.util.Collection<String>> w = m -> waits.getOrDefault(m, List.of()), f = m -> fml.getOrDefault(m, List.of());
        assertEquals(List.of(), ConstructionOrder1201.withoutCycles("booster", w, f));
        assertEquals(List.of("base", "late"), ConstructionOrder1201.withoutCycles("addon", w, f));
        assertEquals(List.of(), ConstructionOrder1201.withoutCycles("a", w, f), "two mods that require each other");
        assertEquals(List.of(), ConstructionOrder1201.withoutCycles("b", w, f));
        assertEquals(List.of("a"), ConstructionOrder1201.withoutCycles("c", w, f));
        // the base mod starts only after a mod behind the waiting one
        java.util.function.Function<String, java.util.Collection<String>> far = m -> m.equals("base") ? List.of("x") : m.equals("x") ? List.of("addon") : List.of();
        assertEquals(List.of("late"), ConstructionOrder1201.withoutCycles("addon", w, far));
    }
}
