package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** BYG (1.16.5) registers its own end stone in Blocks.register: vanilla's, built and replaced, is left out of the freeze. */
class ReplacedRegistrationsTest {
    @AfterEach
    void forget() {
        ReplacedRegistrations.clear();
    }

    @Test
    void aReplacedObjectIsLeftOutAndAKeptOneIsNot() {
        Object vanilla = new Object(), mods = new Object(), kept = new Object(), stray = new Object();
        assertSame(mods, ReplacedRegistrations.note(vanilla, mods), "the call answers the hook's object");
        assertSame(kept, ReplacedRegistrations.note(kept, kept));
        assertTrue(ReplacedRegistrations.replaced(vanilla));
        assertFalse(ReplacedRegistrations.replaced(kept));
        assertFalse(ReplacedRegistrations.replaced(mods));
        Map<Object, String> pending = new LinkedHashMap<>();
        pending.put(vanilla, "holder");
        pending.put(stray, "holder");
        assertEquals(1, IntrusiveHolders.rebuildWithout(pending, ReplacedRegistrations::replaced).dropped());
        assertEquals(java.util.Set.of(stray), pending.keySet(), "an object built and never registered for another reason still fails the freeze");
    }
}
