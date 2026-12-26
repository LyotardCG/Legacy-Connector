package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.worldgen.LegacySearches.Action;

/** What one command, packet, click or teleport of legacy code may load. */
class LegacyActionsTest {
    private static int greedy() {
        int got = 0;
        while (got < 10_000 && LegacySearches.take()) got++;
        return got;
    }

    @Test
    void eachKindHasItsBoundAndItEndsWithTheAction() {
        for (Action kind : Action.values()) assertEquals(kind.chunks, LegacySearches.<Integer>action(kind, LegacyActionsTest::greedy));
        assertTrue(Action.ARRIVAL.chunks >= 26 * 26, "a portal search of 200 blocks around");
        assertFalse(LegacySearches.inAction());
    }

    @Test
    void aTeleportInsideAPacketHasItsOwnBound() {
        LegacySearches.action(Action.REQUEST, () -> {
            assertTrue(LegacySearches.take());
            assertEquals(Action.ARRIVAL.chunks, LegacySearches.<Integer>action(Action.ARRIVAL, LegacyActionsTest::greedy));
            assertEquals(Action.REQUEST.chunks - 1, greedy());
        });
    }

    @Test
    void aStructureSearchInsideAnActionObeysBoth() {
        assertEquals(Action.CLICK.chunks, LegacySearches.<Integer>action(Action.CLICK,
                () -> LegacySearches.run(new Object(), "Stronghold", 0, 0, true, LegacyActionsTest::greedy)));
    }

    @Test
    void whatRunsWhileAChunkIsAwaitedIsNotPartOfTheAction() {
        LegacySearches.action(Action.CLICK, () -> {
            LegacySearches.suspended(() -> assertFalse(LegacySearches.inAction()));
            assertTrue(LegacySearches.inAction());
        });
        try {
            LegacySearches.action(Action.CLICK, () -> {
                throw new IllegalStateException();
            });
        } catch (IllegalStateException expected) {
            assertFalse(LegacySearches.inAction());
        }
    }

    @Test
    void withoutAPlayerThereIsNoClick() {
        assertFalse(LegacySearches.<Boolean>click(null, LegacySearches::inAction));
    }
}
