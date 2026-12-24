package org.kylepitcock.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** #470: a legacy write of guiScale is plain data at once and reaches the game's option once, later, only when it still differs. */
class LegacyGuiScaleTest {
    private final int[] option = {3};
    private final List<Runnable> deferred = new ArrayList<>();
    private final List<Integer> applied = new ArrayList<>();

    @BeforeEach
    void clean() {
        LegacyGuiScale.reset();
    }

    private void write(int v) {
        LegacyGuiScale.write(v, deferred::add, () -> option[0], x -> {
            applied.add(x);
            option[0] = x;
        });
    }

    private int read() {
        return LegacyGuiScale.read(() -> option[0]);
    }

    private void runDeferred() {
        List<Runnable> now = new ArrayList<>(deferred);
        deferred.clear();
        now.forEach(Runnable::run);
    }

    @Test
    void setAndRestoreDuringInitNeverResizes() {
        // Botania's getMaxAllowedScale: old = guiScale; guiScale = 0; new ScaledResolution(mc); guiScale = old
        int old = read();
        write(0);
        assertEquals(0, read(), "the legacy reader (ScaledResolution) sees the written value at once");
        write(old);
        assertEquals(3, read());
        assertTrue(applied.isEmpty(), "nothing reaches the game's option while the screen initialises");
        assertEquals(1, deferred.size(), "one deferred task for both writes");
        runDeferred();
        assertTrue(applied.isEmpty(), "restored to the option's value: no resize at all");
    }

    @Test
    void aLastingChangeIsAppliedOnceAfterwards() {
        write(1);
        write(2);
        assertTrue(applied.isEmpty());
        runDeferred();
        assertEquals(List.of(2), applied);
        assertEquals(2, read(), "after the apply legacy code reads the game's option again");
        assertTrue(deferred.isEmpty());
    }

    @Test
    void negativeValuesClampToAuto() {
        write(-4);
        assertEquals(0, read());
    }

    @Test
    void theReentryGuardSkipsANestedRun() {
        ReentryGuard guard = new ReentryGuard();
        int[] depth = {0, 0};
        Runnable[] self = new Runnable[1];
        self[0] = () -> {
            depth[0]++;
            depth[1] = Math.max(depth[1], depth[0]);
            assertFalse(guard.run(self[0]), "the nested init is skipped");
            depth[0]--;
        };
        assertTrue(guard.run(self[0]));
        assertEquals(1, depth[1]);
        assertFalse(guard.running());
        assertTrue(guard.run(() -> {}), "the guard is free again afterwards");
    }
}
