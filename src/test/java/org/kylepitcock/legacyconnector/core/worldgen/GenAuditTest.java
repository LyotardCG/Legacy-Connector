package org.kylepitcock.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.core.degraded.Degraded;
import org.kylepitcock.legacyconnector.core.degraded.Degraded.Category;

class GenAuditTest {
    private static final class Gen {}

    @BeforeEach
    void clear() {
        Degraded.reset();
        Degraded.setQuiet(true);
        GenAudit.reset();
    }

    @Test
    void countsPerRunAndOutcomeAndIgnoresWritesOutsideARun() {
        GenAudit.write(GenAudit.Outcome.APPLIED); // no run: ignored
        var run = GenAudit.begin("mod", new Gen(), "minecraft:overworld");
        for (int i = 0; i < 10; i++) GenAudit.write(GenAudit.Outcome.APPLIED);
        for (int i = 0; i < 4; i++) GenAudit.write(GenAudit.Outcome.DROPPED_OUTSIDE_REGION);
        GenAudit.write(GenAudit.Outcome.TILE_LOST);
        GenAudit.end(run);
        String prefix = Gen.class.getName() + " [minecraft:overworld] ";
        assertEquals(10, Degraded.count(Category.GEN_WRITE, "mod", prefix + "block applied"));
        assertEquals(4, Degraded.count(Category.GEN_WRITE, "mod", prefix + "block dropped: outside the region"));
        assertEquals(1, Degraded.count(Category.GEN_TILE, "mod", prefix + "tile entity lost (outside the world or region)"));
        assertEquals(1, Degraded.count(Category.GEN_FEATURE, "mod", prefix + "ran"));
        assertFalse(GenAudit.active());
    }

    @Test
    void aGeneratorRegisteredButNeverRunIsListed() {
        GenAudit.registered("mod", new Gen());
        Degraded.summaryLines(5); // flush hooks run when the file is written
        Degraded.setFileForTests(null);
        Degraded.writeFile("test");
        assertEquals(1, Degraded.count(Category.GEN_FEATURE, "mod", Gen.class.getName() + " registered but NEVER RAN this session"));
        var run = GenAudit.begin("mod", new Gen(), "d");
        GenAudit.end(run);
        Degraded.writeFile("test");
        assertEquals(0, Degraded.count(Category.GEN_FEATURE, "mod", Gen.class.getName() + " registered but NEVER RAN this session"));
    }

    @Test
    void nestedRunsRestoreTheOuterOne() {
        var outer = GenAudit.begin("m", new Gen(), "a");
        var inner = GenAudit.begin("m", new Gen(), "b");
        GenAudit.write(GenAudit.Outcome.APPLIED);
        GenAudit.end(inner);
        assertTrue(GenAudit.active());
        GenAudit.end(outer);
        assertFalse(GenAudit.active());
    }
}
