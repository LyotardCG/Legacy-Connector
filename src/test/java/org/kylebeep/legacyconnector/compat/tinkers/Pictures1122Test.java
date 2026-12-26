package org.kylebeep.legacyconnector.compat.tinkers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

class Pictures1122Test {
    private static BufferedImage filled(int w, int h, int argb) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) image.setRGB(x, y, argb);
        return image;
    }

    @Test
    void theShapeIsDarkerAndTheRestStays() {
        BufferedImage blank = filled(16, 16, 0xFF808080);
        blank.setRGB(8, 8, 0);
        BufferedImage out = Pictures1122.cutOut(blank, filled(16, 16, 0xFFFFFFFF));
        assertEquals(0xFF808080, out.getRGB(0, 0));
        assertTrue((out.getRGB(7, 7) & 255) < 0x60);
        assertTrue((out.getRGB(14, 14) & 255) > 0x80); // the edge
        assertEquals(0, out.getRGB(8, 8)); // the blank's own holes
    }

    @Test
    void anAnimatedShapeGivesItsFirstFrame() {
        BufferedImage strip = new BufferedImage(16, 32, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < 16; x++) for (int y = 16; y < 32; y++) strip.setRGB(x, y, -1);
        assertEquals(0xFF808080, Pictures1122.cutOut(filled(16, 16, 0xFF808080), strip).getRGB(7, 7));
    }

    @Test
    void theButtonKeepsTheSheetsFrames() {
        BufferedImage out = Pictures1122.button(filled(256, 256, 0xFF123456), filled(16, 16, 0xFFABCDEF));
        assertEquals(0, out.getRGB(0, 0));
        assertEquals(0xFFABCDEF, out.getRGB(1, 1));
        assertEquals(0xFFABCDEF, out.getRGB(16, 16));
        assertEquals(0, out.getRGB(17, 17));
        assertEquals(0xFF123456, out.getRGB(150, 240));
    }

    @Test
    void eachAddedPictureGetsACellOfItsOwn() {
        BufferedImage sheet = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
        sheet.setRGB(5, 5, -1); // the first icon is taken
        int[] first = Pictures1122.free(sheet);
        assertEquals(1, first[0]);
        sheet = Pictures1122.button(sheet, filled(16, 16, 0xFFABCDEF), first[0], first[1]);
        assertEquals(-1, sheet.getRGB(5, 5));
        assertEquals(0xFFABCDEF, sheet.getRGB(18 + 1, 1));
        assertEquals(2, Pictures1122.free(sheet)[0]);
        assertEquals(0, Pictures1122.free(filled(256, 256, -1))[0]); // a full sheet
    }
}
