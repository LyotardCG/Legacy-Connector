package org.kylepitcock.legacyconnector.v1_20_1.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import net.minecraft.server.packs.PackType;
import org.junit.jupiter.api.Test;

class MapIcons1201Test {
    private static byte[] solid(int argb) throws IOException {
        BufferedImage img = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) img.setRGB(x, y, argb);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    @Test
    void eachIconSitsInItsOldCellOfTheSixteenBySixteenGrid() throws IOException {
        byte[] frame = solid(0xFF00FF00);
        byte[] redX = solid(0xFFFF0000);
        byte[] swampHut = solid(0xFF0000FF);
        byte[] sheet = MapIcons1201.build(name -> switch (name) {
            case "frame" -> new ByteArrayInputStream(frame);
            case "red_x" -> new ByteArrayInputStream(redX);
            case "swamp_hut" -> new ByteArrayInputStream(swampHut);
            default -> null;
        });
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(sheet));
        assertEquals(128, img.getWidth());
        assertEquals(128, img.getHeight());
        assertEquals(0xFF00FF00, img.getRGB(8 + 3, 3), "frame is icon 1");
        assertEquals(0xFFFF0000, img.getRGB(10 * 8 + 7, 8 + 7), "red_x is icon 26: row 1, column 10");
        assertEquals(0xFF0000FF, img.getRGB(1 * 8 + 2, 2 * 8 + 2), "swamp_hut is icon 33: row 2, column 1");
        assertEquals(0, img.getRGB(3, 3) >>> 24, "a missing icon leaves its cell clear");
    }

    @Test
    void onlyTheAssetPackGetsTheSheet() {
        Map<String, Supplier<byte[]>> data = new HashMap<>();
        MapIcons1201.contribute(PackType.SERVER_DATA, data);
        assertTrue(data.isEmpty());
        Map<String, Supplier<byte[]>> assets = new HashMap<>();
        MapIcons1201.contribute(PackType.CLIENT_RESOURCES, assets);
        assertNotNull(assets.get("assets/minecraft/textures/map/map_icons.png"));
    }
}
