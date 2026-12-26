package org.kylebeep.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class Tooltip1192Test {
    /** The nine calls of 1.18.2's Screen.renderTooltipInternal for a box at 10, 20 of 30 by 40. */
    @Test
    void theBoxIsMadeOfTheOldRectanglesInTheirOrder() {
        int a = 1, b = 2, s = 3, e = 4;
        assertEquals(List.of(
                new Tooltip1192.Rect(7, 16, 43, 17, 400, a, a),
                new Tooltip1192.Rect(7, 63, 43, 64, 400, b, b),
                new Tooltip1192.Rect(7, 17, 43, 63, 400, a, b),
                new Tooltip1192.Rect(6, 17, 7, 63, 400, a, b),
                new Tooltip1192.Rect(43, 17, 44, 63, 400, a, b),
                new Tooltip1192.Rect(7, 18, 8, 62, 400, s, e),
                new Tooltip1192.Rect(42, 18, 43, 62, 400, s, e),
                new Tooltip1192.Rect(7, 17, 43, 18, 400, s, s),
                new Tooltip1192.Rect(7, 62, 43, 63, 400, e, e)), Tooltip1192.rects(10, 20, 30, 40, 400, a, b, s, e));
    }
}
