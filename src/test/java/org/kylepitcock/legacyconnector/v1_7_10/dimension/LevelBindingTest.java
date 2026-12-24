package org.kylepitcock.legacyconnector.v1_7_10.dimension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Two levels of one 1.7.10 mod dimension (the named key and the old {@code legacyconnector:dim_<id>}) each have a generator. Each generator
 * belongs to the level that loads with it, and a mod chunk provider made over another level (or over the level found by id) is made again.
 */
class LevelBindingTest {
    private final Object named = new Object();
    private final Object oldKey = new Object();

    @Test
    void eachGeneratorKeepsItsOwnLevel() {
        LevelBinding<Object> a = new LevelBinding<>(), b = new LevelBinding<>();
        assertNull(a.own(), "before a level loads, the level found by id stands in");
        assertFalse(a.bind(named), "nothing made yet: nothing to make again");
        assertFalse(b.bind(oldKey));
        assertSame(named, a.own());
        assertSame(oldKey, b.own(), "the old key's generator uses the old key's level, not the named one");
        // a later load of another level does not move a bound generator
        assertFalse(a.bind(oldKey));
        assertSame(named, a.own());
    }

    @Test
    void providerMadeOverAnotherLevelIsMadeAgain() {
        LevelBinding<Object> g = new LevelBinding<>();
        g.made(null); // made before any level loaded with it: over the level found by id (the named one)
        assertTrue(g.bind(oldKey), "made over the level found by id, bound to the old key: made again");
        g.dropped();
        g.made(g.own());
        assertFalse(g.bind(named), "already bound");

        LevelBinding<Object> same = new LevelBinding<>();
        assertFalse(same.bind(named));
        same.made(same.own());
        assertFalse(same.bind(named), "made over its own level: kept");
    }
}
