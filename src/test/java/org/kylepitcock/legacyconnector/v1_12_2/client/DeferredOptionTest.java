package org.kylepitcock.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** ambientOcclusion: a legacy write around a mod's own rendering must not rebuild every render section (twice) in the middle of a frame. */
class DeferredOptionTest {
    private final DeferredOption ao = DeferredOption.AMBIENT_OCCLUSION;
    private final boolean[] option = {true};
    private final List<Runnable> deferred = new ArrayList<>();
    private final List<Boolean> applied = new ArrayList<>();

    @BeforeEach
    void clean() {
        ao.reset();
    }

    // as GameSettings: the modern option on reads as 1.12's maximum (2), a write turns it on for any non-zero value
    private int modern() {
        return option[0] ? 2 : 0;
    }

    private void write(int v) {
        ao.write(v, deferred::add, this::modern, x -> {
            applied.add(x != 0);
            option[0] = x != 0;
        });
    }

    private void runDeferred() {
        List<Runnable> now = new ArrayList<>(deferred);
        deferred.clear();
        now.forEach(Runnable::run);
    }

    @Test
    void offAroundAModsRenderingNeverRebuilds() {
        int old = ao.read(this::modern);
        write(0);
        assertEquals(0, ao.read(this::modern), "the mod reads its own write back at once");
        write(old);
        assertTrue(applied.isEmpty(), "nothing reaches the option inside the frame");
        runDeferred();
        assertTrue(applied.isEmpty(), "restored: allChanged never runs");
    }

    @Test
    void aLastingChangeAppliesOnce() {
        write(0);
        write(0);
        assertEquals(1, deferred.size());
        runDeferred();
        assertEquals(List.of(false), applied);
        assertEquals(0, ao.read(this::modern));
    }

    @Test
    void minimumAndMaximumAreBothOn() {
        write(1);
        assertEquals(1, ao.read(this::modern), "1.12's minimum reads back as written until applied");
        runDeferred();
        assertEquals(List.of(true), applied, "the apply is a no-op on the modern option (already on), so allChanged does not run");
        assertEquals(2, ao.read(this::modern));
    }

    @Test
    void theOptionsAreIndependent() {
        DeferredOption.GUI_SCALE.reset();
        write(0);
        assertEquals(5, DeferredOption.GUI_SCALE.read(() -> 5));
    }
}
