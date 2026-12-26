package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LegacyFontWidthsTest {
    @Test
    void widthIsLastOpaqueColumnPlusOneAndSpaceIsFour() {
        int w = 128, h = 128;
        int[] pixels = new int[w * h];
        // 'A' (65: column 1, row 4): pixels in columns 0 to 4 of its 8 pixel cell
        for (int x = 0; x <= 4; x++) pixels[(4 * 8 + 3) * w + 8 + x] = 0xFF000000;
        int[] width = new int[256];
        LegacyFontWidths.measure(pixels, w, h, width);
        assertEquals(6, width['A']);
        assertEquals(4, width[' ']);
        assertEquals(1, width['B']);
    }

    @Test
    void doubleResolutionSheetKeepsTheEightPixelScale() {
        int w = 256, h = 256;
        int[] pixels = new int[w * h];
        for (int x = 0; x <= 9; x++) pixels[(4 * 16) * w + 16 + x] = 0xFF000000;
        int[] width = new int[256];
        LegacyFontWidths.measure(pixels, w, h, width);
        assertEquals(6, width['A']);
    }
}
