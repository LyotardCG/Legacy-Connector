package org.kylepitcock.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * 1.16's {@code withSeed(long)} of a mod's generator or biome source (an override of the game's method 1.18 removed) is found on the class or a
 * superclass below the game's base, so the layer asks it for the world's seed as 1.16 did; a class without one, or with a static or unrelated
 * {@code withSeed}, has none. The game's base stands in as a plain class here (no game class loads without the game's bootstrap).
 */
class WithSeed1165Test {
    static class Base {
    }

    static class ModGenerator extends Base {
        final long seed;

        ModGenerator(long seed) {
            this.seed = seed;
        }

        public Base withSeed(long seed) {
            return new ModGenerator(seed);
        }
    }

    static class ModGeneratorSubclass extends ModGenerator {
        ModGeneratorSubclass() {
            super(0);
        }
    }

    static class Plain extends Base {
        public static Base withSeed(long seed) {
            return null;
        }

        public String withSeed(int seed) {
            return "";
        }
    }

    @Test
    void ownOverrideIsFoundBelowTheBase() throws Exception {
        var m = Levels1165.ownWithSeed(ModGenerator.class, Base.class);
        assertNotNull(m);
        assertEquals(42L, ((ModGenerator) m.invoke(new ModGenerator(0), 42L)).seed);
        assertNotNull(Levels1165.ownWithSeed(ModGeneratorSubclass.class, Base.class), "inherited from the mod's own superclass");
    }

    @Test
    void noOverrideNoMethod() {
        assertNull(Levels1165.ownWithSeed(Base.class, Base.class));
        assertNull(Levels1165.ownWithSeed(Plain.class, Base.class), "a static withSeed or one of another shape is not 1.16's");
    }
}
