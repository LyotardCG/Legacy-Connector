package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The stand-in for 1.20.1's ClientBundleTooltip.Texture keeps 1.20.1's constants in order with their sheet regions (x, y, w, h). */
class BundleTooltipTexture1201Test {
    @Test
    void regionsAreThoseOf1201() {
        String[] names = {"SLOT", "BLOCKED_SLOT", "BORDER_VERTICAL", "BORDER_HORIZONTAL_TOP", "BORDER_HORIZONTAL_BOTTOM", "BORDER_CORNER_TOP",
                "BORDER_CORNER_BOTTOM"};
        int[][] regions = {{0, 0, 18, 20}, {0, 40, 18, 20}, {0, 18, 1, 20}, {0, 20, 18, 1}, {0, 60, 18, 1}, {0, 20, 1, 1}, {0, 60, 1, 1}};
        BundleTooltipTexture1201[] values = BundleTooltipTexture1201.values();
        assertEquals(names.length, values.length);
        for (int i = 0; i < values.length; i++) {
            assertEquals(names[i], values[i].name());
            assertArrayEquals(regions[i], new int[]{values[i].x, values[i].y, values[i].w, values[i].h}, names[i]);
        }
    }
}
