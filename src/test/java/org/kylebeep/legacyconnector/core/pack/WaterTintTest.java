package org.kylebeep.legacyconnector.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.color.ColorSpace;
import java.awt.image.BufferedImage;
import java.awt.image.ComponentColorModel;
import java.awt.image.DataBuffer;
import java.awt.image.IndexColorModel;
import java.awt.image.Raster;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** The water textures come out blue whatever kind of PNG they are stored as. */
class WaterTintTest {
    private static final int EXPECTED = 180 << 24 | 100 * 0x3F / 255 << 16 | 100 * 0x76 / 255 << 8 | 100 * 0xE4 / 255;

    private static int tinted(BufferedImage image) throws Exception {
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(image, "png", png);
        return ImageIO.read(new ByteArrayInputStream(WaterTint.tint(png.toByteArray()))).getRGB(0, 0);
    }

    @Test
    void aGreyscaleTextureBecomesBlue() throws Exception {
        var model = new ComponentColorModel(ColorSpace.getInstance(ColorSpace.CS_GRAY), true, false, java.awt.Transparency.TRANSLUCENT, DataBuffer.TYPE_BYTE);
        var raster = Raster.createInterleavedRaster(DataBuffer.TYPE_BYTE, 1, 1, 2, null);
        raster.setPixel(0, 0, new int[] {100, 180});
        assertEquals(Integer.toHexString(EXPECTED), Integer.toHexString(tinted(new BufferedImage(model, raster, false, null))));
    }

    /** A palette PNG, as vanilla's water_still and water_flow are: two greys at alpha 0xB4. */
    @Test
    void aGreyPaletteTextureBecomesBlue() throws Exception {
        byte[] grey = {(byte) 0xA5, (byte) 0xFF};
        byte[] alpha = {(byte) 0xB4, (byte) 0xB4};
        BufferedImage image = new BufferedImage(2, 1, BufferedImage.TYPE_BYTE_INDEXED, new IndexColorModel(8, 2, grey, grey, grey, alpha));
        image.getRaster().setSample(1, 0, 0, 1);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(image, "png", png);
        BufferedImage tinted = ImageIO.read(new ByteArrayInputStream(WaterTint.tint(png.toByteArray())));
        assertEquals(0xB43F76E4, tinted.getRGB(1, 0));
        assertEquals(0xB4284C93, tinted.getRGB(0, 0));
    }

    @Test
    void aColourTextureBecomesTheSameBlue() throws Exception {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, 180 << 24 | 0x646464);
        assertEquals(Integer.toHexString(EXPECTED), Integer.toHexString(tinted(image)));
    }
}
