package org.kylepitcock.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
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
}
