package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.function.Function;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** The old chest pictures: every pixel says which picture and which place it came from. */
class LegacyChestSheetsTest {
    private static final int LEFT = 0x10, RIGHT = 0x20, SINGLE = 0x30;

    private static byte[] png(int id) {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) image.setRGB(x, y, 0xFF000000 | id << 16 | x << 8 | y);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, "png", out);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    private static final Function<String, byte[]> GAME = path -> png(path.endsWith("_left") ? LEFT : path.endsWith("_right") ? RIGHT : SINGLE);

    private static void from(BufferedImage sheet, int x, int y, int id, int fromX, int fromY) {
        assertEquals(Integer.toHexString(0xFF000000 | id << 16 | fromX << 8 | fromY), Integer.toHexString(sheet.getRGB(x, y)), x + "," + y);
    }

    @Test
    void aSingleChestIsTurnedOver() throws IOException {
        BufferedImage s = ImageIO.read(new ByteArrayInputStream(LegacyChestSheets.compose("normal", false, GAME)));
        assertEquals(64, s.getWidth());
        from(s, 14, 0, SINGLE, 28, 13); // the lid's outside
        from(s, 28, 0, SINGLE, 14, 13); // its inside
        from(s, 14, 14, SINGLE, 55, 18); // front
        from(s, 42, 14, SINGLE, 27, 18); // back
        from(s, 0, 14, SINGLE, 13, 18); // the sides stay
        from(s, 28, 33, SINGLE, 41, 42);
        from(s, 1, 1, SINGLE, 5, 4); // the lock's front
    }

    @Test
    void aDoubleChestIsTheRightAndTheLeftOne() throws IOException {
        BufferedImage s = ImageIO.read(new ByteArrayInputStream(LegacyChestSheets.compose("normal", true, GAME)));
        assertEquals(128, s.getWidth());
        from(s, 14, 0, RIGHT, 29, 13);
        from(s, 29, 0, LEFT, 29, 13);
        from(s, 14, 14, RIGHT, 57, 18); // the front's left half
        from(s, 29, 14, LEFT, 57, 18);
        from(s, 58, 33, LEFT, 28, 42); // the back is seen from the other side
        from(s, 73, 33, RIGHT, 28, 42);
        from(s, 0, 33, RIGHT, 13, 42);
        from(s, 44, 33, LEFT, 42, 42);
        from(s, 1, 1, RIGHT, 3, 4); // the lock, one pixel from each
        from(s, 2, 1, LEFT, 3, 4);
    }
}
