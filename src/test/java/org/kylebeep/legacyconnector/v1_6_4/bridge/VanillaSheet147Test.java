package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** /terrain.png put together from the single textures, for mods that read the sheet from the class path. */
class VanillaSheet147Test {
    private static byte[] png(int height, int first, int rest) {
        try {
            var image = new BufferedImage(16, height, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < height; y++) for (int x = 0; x < 16; x++) image.setRGB(x, y, y < 16 ? first : rest);
            var out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void tilesLieWhereTheOldSheetHadThem() throws Exception {
        byte[] sheet = SpriteSheets147.vanillaSheet(true, path -> switch (path) {
            case "textures/blocks/dirt.png" -> png(16, 0xFF112233, 0);
            case "textures/blocks/cobblestone.png" -> png(64, 0xFF445566, 0xFFFFFFFF); // a strip of frames: the first one
            default -> null;
        });
        var image = ImageIO.read(new ByteArrayInputStream(sheet));
        assertEquals(256, image.getWidth());
        assertEquals(256, image.getHeight());
        assertEquals(0xFF112233, image.getRGB(2 * 16, 0));
        assertEquals(0xFF112233, image.getRGB(2 * 16 + 15, 15));
        assertEquals(0xFF445566, image.getRGB(0, 16));
        assertEquals(0xFF445566, image.getRGB(15, 31));
        assertEquals(0, image.getRGB(16, 0) >>> 24);
    }

    @Test
    void noSheetWithoutTextures() {
        assertNull(SpriteSheets147.vanillaSheet(false, path -> null));
    }
}
