package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** 1.16's PngSizeInfo and TextureUtil.readResourceAsString. */
class Images1165Test {
    @Test
    void aPngInfoReadsTheSizeFromTheHeader() throws IOException {
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(7, 5, BufferedImage.TYPE_INT_ARGB), "png", png);
        PngInfo1165 info = new PngInfo1165("test.png", new ByteArrayInputStream(png.toByteArray()));
        assertEquals(7, info.width);
        assertEquals(5, info.height);
    }

    @Test
    void aResourceReadsAsAsciiTextOrNull() {
        assertEquals("{\"a\":1}", Images1165.readResourceAsString(new ByteArrayInputStream("{\"a\":1}".getBytes(StandardCharsets.US_ASCII))));
        assertNull(Images1165.readResourceAsString(new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("broken");
            }
        }));
    }
}
