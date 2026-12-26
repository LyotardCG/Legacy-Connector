package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The batch count behind {@code legacyconnector.memoryLog}: which flush a batch belongs to and what could have been one batch. */
class DrawStatsTest {
    private static final Object TYPE_A = new Object(), TYPE_B = new Object();

    private static void flush(DrawStats s, String reason, Object type, int batches) {
        DrawStats.Open outer = s.beginFlush(reason, type);
        for (int i = 0; i < batches; i++) s.upload(true);
        s.endFlush(outer);
    }

    @Test
    void batchesBelongToTheFlushThatDrewThem() {
        DrawStats s = new DrawStats();
        flush(s, "mask", TYPE_A, 2);
        flush(s, "mask", null, 0);
        s.upload(true);
        s.upload(false);
        DrawStats.Row r = s.row("mask");
        assertEquals(2, r.calls);
        assertEquals(2, r.batches);
        assertEquals(1, r.empty);
        assertTrue(s.report().contains("4.0 uploaded, 1.0 in legacy renderers"), s.report());
    }

    @Test
    void aFlushInsideAnotherKeepsBothApart() {
        DrawStats s = new DrawStats();
        DrawStats.Open outer = s.beginFlush("outer", TYPE_A);
        s.upload(true);
        flush(s, "inner", TYPE_B, 1);
        s.upload(true);
        s.endFlush(outer);
        assertEquals(2, s.row("outer").batches);
        assertEquals(0, s.row("outer").empty);
        assertEquals(1, s.row("inner").batches);
    }

    @Test
    void sameTypeOnlyCountsNeighbours() {
        DrawStats s = new DrawStats();
        flush(s, "mask", TYPE_A, 1);
        flush(s, "mask", null, 0); // nothing drawn: still neighbours
        flush(s, "mask", TYPE_A, 1);
        assertEquals(1, s.row("mask").sameType);
        s.upload(true); // another batch in between
        flush(s, "mask", TYPE_A, 1);
        flush(s, "mask", TYPE_B, 1);
        flush(s, "mask", TYPE_A, 1);
        assertEquals(1, s.row("mask").sameType);
        s.frame(1, 100); // nor across frames
        flush(s, "mask", TYPE_A, 1);
        assertEquals(1, s.row("mask").sameType);
    }

    @Test
    void sameValueCountsOnlyWhatDrewAndOnlyOnce() {
        DrawStats s = new DrawStats();
        s.sameValue(true);
        flush(s, "mask", TYPE_A, 1);
        flush(s, "mask", TYPE_A, 1);
        s.sameValue(true);
        flush(s, "mask", null, 0);
        assertEquals(1, s.row("mask").sameValue);
    }

    @Test
    void reportsPerFrameAtTheIntervalAndStartsAgain() {
        DrawStats s = new DrawStats();
        assertNull(s.frame(1000, 100));
        flush(s, "few", TYPE_A, 1);
        flush(s, "many", TYPE_B, 3);
        s.query("stencil", 16);
        String line = s.frame(1100, 100);
        assertTrue(line.startsWith("Batches per frame over 2 frames: 2.0 uploaded"), line);
        assertTrue(line.indexOf("many: 1.5 batches") < line.indexOf("few: 0.5 batches"), line);
        assertTrue(line.contains("GL queries, stencil: 8.0"), line);
        assertNull(s.frame(1150, 100));
        assertFalse(s.report().contains("many"));
    }

    @Test
    void aViewIsCountedOnItsOwnAndKeepsItsAnswer() {
        DrawStats s = new DrawStats();
        flush(s, "before", TYPE_A, 5);
        s.beginView();
        assertNull(s.frame(1000, 100));
        flush(s, "mask", TYPE_A, 2);
        s.countUniform(true);
        s.countUniform(false);
        s.countUniform(false);
        assertNull(s.frame(5000, 100), "no line in the middle of a view");
        String line = s.finishView("doors");
        assertTrue(line.startsWith("VIEW doors: Batches per frame over 2 frames: 1.0 uploaded"), line);
        assertTrue(line.contains("uniforms: 0.5 sent, 1.0 left out"), line);
        assertFalse(line.contains("before"), line);
        flush(s, "after", TYPE_A, 1);
        assertEquals(line, s.finishView("doors"));
    }
}
