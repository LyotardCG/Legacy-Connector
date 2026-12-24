package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import net.minecraft.world.damagesource.CombatEntry;
import net.minecraft.world.damagesource.CombatTracker;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.junit.jupiter.api.Test;

/**
 * Legacy per-object state 1.20 dropped (b5c021a2e): {@code CombatEntry.getTime()} and {@code LevelChunkSection.bottomBlockY()}. The mixins that record
 * them do not run in unit tests, so this checks the helpers and that the 1.21.1 members the mixins hook still exist.
 */
class LegacyPerObjectState1192Test {
    @Test
    void anEntryAnswersTheTickItWasRecordedAt() {
        CombatEntry recorded = new CombatEntry(null, 1.0F, null, 0.0F);
        CombatEntry other = new CombatEntry(null, 1.0F, null, 0.0F);
        LinkGaps1192.recordedEntry(recorded, 1234);
        assertEquals(1234, LinkGaps1192.getTime(recorded));
        assertEquals(0, LinkGaps1192.getTime(other), "an equal entry no tracker recorded (entries are told apart by identity)");
        assertEquals(0, LinkGaps1192.getTime(null));
    }

    /** CombatTrackerEntryTimeMixin: recordDamage, entries, mob. */
    @Test
    void theCombatTrackerHooksExist() throws Exception {
        assertTrue(Arrays.stream(CombatTracker.class.getDeclaredMethods()).anyMatch(m -> m.getName().equals("recordDamage")));
        CombatTracker.class.getDeclaredField("entries");
        CombatTracker.class.getDeclaredField("mob");
    }

    /** ChunkAccessSectionBottomMixin: the sections array and the index-to-section-y conversion it reads at construction. */
    @Test
    void theChunkHooksExist() throws Exception {
        assertEquals(LevelChunkSection[].class, ChunkAccess.class.getDeclaredField("sections").getType());
        ChunkAccess.class.getMethod("getSectionYFromSectionIndex", int.class);
    }
}
