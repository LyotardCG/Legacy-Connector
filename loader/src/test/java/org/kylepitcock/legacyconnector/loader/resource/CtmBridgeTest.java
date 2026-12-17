package org.kylepitcock.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class CtmBridgeTest {
    private static byte[] sheet(int size) throws Exception {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < size; x++) for (int y = 0; y < size; y++) image.setRGB(x, y, 0xFF000000 | ((x < size / 2 ? 0 : 255) << 16));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private static byte[] meta(String json) {
        return json.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void randomSheetBecomesItsFirstTileAndGetsProperties() throws Exception {
        var converter = new LegacyResourceConverter();
        converter.accept("assets/chisel/textures/blocks/stone/chaotic.png", sheet(32));
        converter.accept("assets/chisel/textures/blocks/stone/chaotic.png.mcmeta", meta("{\"ctm\":{\"ctm_version\":1,\"type\":\"random\",\"extra\":{\"size\":2}}}"));
        Map<String, byte[]> out = converter.finish();
        BufferedImage sprite = ImageIO.read(new ByteArrayInputStream(out.get("assets/chisel/textures/blocks/stone/chaotic.png")));
        assertEquals(16, sprite.getWidth());
        String dir = "assets/minecraft/optifine/ctm/legacyconnector/chisel/blocks_stone_chaotic/";
        for (int i = 0; i < 4; i++) assertNotNull(out.get(dir + i + ".png"));
        String props = new String(out.get(dir + "ctm.properties"), StandardCharsets.UTF_8);
        assertTrue(props.contains("method=random"));
        assertTrue(props.contains("tiles=0-3"));
        assertTrue(props.contains("matchTiles=chisel:blocks/stone/chaotic"));
    }

    @Test
    void patternSheetRepeats() throws Exception {
        var converter = new LegacyResourceConverter();
        converter.accept("assets/chisel/textures/blocks/stone/array.png", sheet(32));
        converter.accept("assets/chisel/textures/blocks/stone/array.png.mcmeta", meta("{\"ctm\":{\"type\":\"pattern\",\"extra\":{\"size\":2}}}"));
        String props = new String(converter.finish().get("assets/minecraft/optifine/ctm/legacyconnector/chisel/blocks_stone_array/ctm.properties"), StandardCharsets.UTF_8);
        assertTrue(props.contains("method=repeat"));
        assertTrue(props.contains("width=2") && props.contains("height=2"));
    }

    @Test
    void otherTypesAndOddSheetsAreLeftAlone() throws Exception {
        var converter = new LegacyResourceConverter();
        byte[] png = sheet(16);
        converter.accept("assets/chisel/textures/blocks/a.png", png);
        converter.accept("assets/chisel/textures/blocks/a.png.mcmeta", meta("{\"ctm\":{\"type\":\"ctm\"}}"));
        converter.accept("assets/chisel/textures/blocks/b.png", sheet(30));
        converter.accept("assets/chisel/textures/blocks/b.png.mcmeta", meta("{\"ctm\":{\"type\":\"random\",\"extra\":{\"size\":4}}}"));
        Map<String, byte[]> out = converter.finish();
        assertEquals(png.length, out.get("assets/chisel/textures/blocks/a.png").length);
        assertFalse(out.keySet().stream().anyMatch(k -> k.startsWith("assets/minecraft/optifine/")));
    }

    /** A 2 x 2 sheet whose tiles have the red values 10, 20, 30 and 40; each further frame adds 1. */
    private static byte[] quarters(int side, int frames) throws Exception {
        BufferedImage image = new BufferedImage(side, side * frames, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < frames; f++) {
            for (int x = 0; x < side; x++) {
                for (int y = 0; y < side; y++) image.setRGB(x, f * side + y, 0xFF000000 | (10 * (1 + x / (side / 2) + 2 * (y / (side / 2))) + f) << 16);
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private static int red(byte[] png, int y) throws Exception {
        return ImageIO.read(new ByteArrayInputStream(png)).getRGB(0, y) >> 16 & 255;
    }

    private static Map<String, byte[]> convert(String name, byte[] png, String mcmeta, byte[] part, String partMeta) throws Exception {
        var converter = new LegacyResourceConverter();
        converter.accept("assets/m/textures/blocks/" + name + ".png", png);
        converter.accept("assets/m/textures/blocks/" + name + ".png.mcmeta", meta(mcmeta));
        if (part != null) converter.accept("assets/m/textures/blocks/" + name + "-ctm.png", part);
        if (partMeta != null) converter.accept("assets/m/textures/blocks/" + name + "-ctm.png.mcmeta", meta(partMeta));
        return converter.finish();
    }

    private static int[] reds(Map<String, byte[]> out, String name, int tiles) throws Exception {
        int[] reds = new int[tiles];
        for (int i = 0; i < tiles; i++) reds[i] = red(out.get("assets/minecraft/optifine/ctm/legacyconnector/m/blocks_" + name + "/" + i + ".png"), 0);
        return reds;
    }

    private static String props(Map<String, byte[]> out, String name) {
        return new String(out.get("assets/minecraft/optifine/ctm/legacyconnector/m/blocks_" + name + "/ctm.properties"), StandardCharsets.UTF_8);
    }

    @Test
    void connectedFaceUsesItsOwnTextureAndTheSheet() throws Exception {
        byte[] face = sheet(16);
        Map<String, byte[]> out = convert("tile", face, "{\"ctm\":{\"type\":\"CTM\",\"textures\":[\"m:blocks/Tile-ctm\"]}}", quarters(32, 1), null);
        assertArrayEquals(new int[] {0, 10, 20, 30, 40}, reds(out, "tile", 5));
        String props = props(out, "tile");
        assertTrue(props.contains("method=ctm_compact") && props.contains("connect=state") && props.contains("innerSeams=true"));
        assertArrayEquals(face, out.get("assets/m/textures/blocks/tile.png"));
    }

    @Test
    void shelfAndPillarSheetsFollowTheOrderOfTheFormat() throws Exception {
        Map<String, byte[]> shelf = convert("shelf", quarters(32, 1), "{\"ctm\":{\"type\":\"CTMH\",\"extra\":{\"ignore_states\":true}}}", null, null);
        assertArrayEquals(new int[] {30, 20, 40, 10}, reds(shelf, "shelf", 4));
        assertTrue(props(shelf, "shelf").contains("method=horizontal") && props(shelf, "shelf").contains("connect=block"));
        assertEquals(10, red(shelf.get("assets/m/textures/blocks/shelf.png"), 0));
        Map<String, byte[]> pillar = convert("cap", sheet(16), "{\"ctm\":{\"type\":\"pillar\",\"textures\":[\"m:blocks/cap-ctm\"]}}", quarters(32, 1), null);
        assertArrayEquals(new int[] {40, 30, 20, 10}, reds(pillar, "cap", 4));
        assertTrue(props(pillar, "cap").contains("method=vertical") && props(pillar, "cap").contains("faces=sides"));
    }

    @Test
    void simpleSheetListsAllFortySevenTiles() throws Exception {
        Map<String, byte[]> out = convert("frame", quarters(32, 1), "{\"ctm\":{\"type\":\"sctm\"}}", null, null);
        assertArrayEquals(new int[] {10, 20, 30, 40}, reds(out, "frame", 4));
        String tiles = props(out, "frame").lines().filter(l -> l.startsWith("tiles=")).findFirst().orElseThrow().substring(6);
        assertEquals(47, tiles.split(" ").length);
        assertEquals("3", tiles.split(" ")[26]);
    }

    @Test
    void animatedSheetIsCutFrameByFrame() throws Exception {
        String animation = "\"animation\":{\"frametime\":4}";
        Map<String, byte[]> out = convert("wave", quarters(32, 3), "{\"ctm\":{\"type\":\"ar\"}," + animation + "}", null, null);
        byte[] tile = out.get("assets/minecraft/optifine/ctm/legacyconnector/m/blocks_wave/3.png");
        for (int f = 0; f < 3; f++) assertEquals(40 + f, red(tile, f * 16));
        assertTrue(new String(out.get("assets/minecraft/optifine/ctm/legacyconnector/m/blocks_wave/3.png.mcmeta"), StandardCharsets.UTF_8).contains("frametime"));
        BufferedImage sprite = ImageIO.read(new ByteArrayInputStream(out.get("assets/m/textures/blocks/wave.png")));
        assertEquals(16, sprite.getWidth());
        assertEquals(48, sprite.getHeight());
    }

    @Test
    void ctmTypeBecomesFiveCompactTiles() throws Exception {
        var converter = new LegacyResourceConverter();
        converter.accept("assets/chisel/textures/blocks/marble/dent.png", sheet(16));
        converter.accept("assets/chisel/textures/blocks/marble/dent-ctm.png", sheet(32));
        converter.accept("assets/chisel/textures/blocks/marble/dent.png.mcmeta",
                meta("{\"ctm\":{\"ctm_version\":1,\"type\":\"ctm\",\"textures\":[\"chisel:blocks/marble/dent-ctm\"]}}"));
        Map<String, byte[]> out = converter.finish();
        String dir = "assets/minecraft/optifine/ctm/legacyconnector/chisel/blocks_marble_dent/";
        for (int i = 0; i < 5; i++) {
            BufferedImage tile = ImageIO.read(new ByteArrayInputStream(out.get(dir + i + ".png")));
            assertEquals(16, tile.getWidth());
        }
        String props = new String(out.get(dir + "ctm.properties"), StandardCharsets.UTF_8);
        assertTrue(props.contains("method=ctm_compact"));
        assertTrue(props.contains("tiles=0-4"));
    }
}
