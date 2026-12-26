package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DescriptionRedrawTest {
    @Test
    void aTileIsDrawnAtMostEverySecond() {
        assertTrue(DescriptionRedraw.due(Long.MIN_VALUE, 0), "never drawn (the difference overflows)");
        assertTrue(DescriptionRedraw.due(Long.MIN_VALUE, 1_000_000));
        assertFalse(DescriptionRedraw.due(100, 100));
        assertFalse(DescriptionRedraw.due(100, 119));
        assertTrue(DescriptionRedraw.due(100, 120));
        assertTrue(DescriptionRedraw.due(100, 5), "another world's time");
    }
}
