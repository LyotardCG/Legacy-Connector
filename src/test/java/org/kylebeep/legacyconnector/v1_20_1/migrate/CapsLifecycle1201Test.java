package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** Which {@code invalidateCaps()} runs when a block entity is removed, and what its failure does. */
class CapsLifecycle1201Test {
    static class Plain {}

    static class Machine extends Plain {
        int invalidated;

        public void invalidateCaps() {
            invalidated++;
        }
    }

    static class Furnace extends Machine {
        int own;

        @Override
        public void invalidateCaps() {
            super.invalidateCaps();
            own++;
        }
    }

    static class Inherits extends Furnace {}

    static class Broken {
        public void invalidateCaps() {
            throw new IllegalStateException("half built");
        }
    }

    static class OtherMethods {
        public static void invalidateCaps() {}
    }

    @Test
    void theNearestOverrideIsFound() {
        assertEquals(Machine.class, CapsLifecycle1201.override(Machine.class).owner());
        assertEquals(Furnace.class, CapsLifecycle1201.override(Inherits.class).owner());
        assertNull(CapsLifecycle1201.override(Plain.class));
        assertNull(CapsLifecycle1201.override(OtherMethods.class));
    }

    @Test
    void itRunsOnceWithItsSuperCall() throws Exception {
        Inherits be = new Inherits();
        CapsLifecycle1201.run(CapsLifecycle1201.override(Inherits.class).handle(), be);
        assertEquals(1, be.own);
        assertEquals(1, be.invalidated);
    }

    @Test
    void aFailureDoesNotStopTheRemoval() throws Exception {
        CapsLifecycle1201.run(CapsLifecycle1201.override(Broken.class).handle(), new Broken());
    }

    /** A class of no translated jar (NeoForge's own mods may have a method of that name) is left alone. */
    @Test
    void aNativeModsMethodIsNotCalled() {
        Machine be = new Machine();
        CapsLifecycle1201.removed(be);
        assertEquals(0, be.invalidated);
    }
}
