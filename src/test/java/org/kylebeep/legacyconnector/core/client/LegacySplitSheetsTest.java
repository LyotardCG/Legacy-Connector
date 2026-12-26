package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/** The removed vanilla GUI sheets put together from the 1.21.1 sprites, at the places 1.16-1.20.1 code blits, and the vanilla files that moved. */
class LegacySplitSheetsTest {
    /** Which texture covers a pixel of the composed sheet; every texture is a single color, at twice its size (a high resolution pack). */
    private static String at(String path, int x, int y) throws IOException {
        LegacySplitSheets.Sheet sheet = LegacySplitSheets.sheets().get(path);
        Map<String, Integer> colors = new HashMap<>();
        Map<String, LegacySplitSheets.Part> parts = new HashMap<>();
        for (LegacySplitSheets.Part p : sheet.parts()) {
            if (parts.putIfAbsent(p.texture(), p) == null) colors.put(p.texture(), 0xFF000000 | (colors.size() + 1));
        }
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(LegacySplitSheets.compose(sheet,
                name -> solid(parts.get(name).width() * 2, parts.get(name).height() * 2, colors.get(name)))));
        assertEquals(sheet.width(), image.getWidth());
        assertEquals(sheet.height(), image.getHeight());
        int color = image.getRGB(x, y);
        return colors.entrySet().stream().filter(e -> e.getValue() == color).map(e -> e.getKey().replace("gui/sprites/", "")).findFirst().orElse("");
    }

    private static byte[] solid(int width, int height, int argb) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) image.setRGB(x, y, argb);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, "png", out);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    @Test
    void spritesLandWhereLegacyCodeBlitsThem() throws IOException {
        // ImageButton(x, y, 20, 18, 0, 0, 19, recipe_button.png)
        assertEquals("recipe_book/button", at("gui/recipe_button", 19, 17));
        assertEquals("", at("gui/recipe_button", 0, 18));
        assertEquals("recipe_book/button_highlighted", at("gui/recipe_button", 0, 19));
        // Checkbox: u 20 when focused, v 20 when selected, on a 64 pixel sheet
        assertEquals("widget/checkbox_highlighted", at("gui/checkbox", 20, 0));
        assertEquals("widget/checkbox_selected", at("gui/checkbox", 0, 20));
        // BossHealthOverlay: v = color * 10 (+ 5 progress), 80 + (overlay - 1) * 10
        assertEquals("boss_bar/blue_progress", at("gui/bars", 100, 15));
        assertEquals("boss_bar/white_background", at("gui/bars", 0, 60));
        assertEquals("boss_bar/notched_20_progress", at("gui/bars", 181, 119));
        // the server list's move up arrow at 96, the resource pack list's at 111
        assertEquals("server_list/move_up", at("gui/server_selection", 96, 0));
        assertEquals("server_list/move_up_highlighted", at("gui/resource_packs", 111, 32));
        assertEquals("world_list/error_highlighted", at("gui/world_selection", 127, 63));
        // the handle row is drawn from its left and right 4 pixels
        assertEquals("widget/slider_handle", at("gui/slider", 199, 59));
        assertEquals("widget/slider_highlighted", at("gui/slider", 0, 20));
        assertEquals("icon/accessibility", at("gui/accessibility", 10, 30));
        assertEquals("gui/container/villager", at("gui/container/villager2", 511, 255));
        assertEquals("container/villager/scroller_disabled", at("gui/container/villager2", 6, 199));
        assertEquals("advancements/goal_frame_unobtained", at("gui/advancements/widgets", 52, 154));
        assertEquals("advancements/tab_right_bottom_selected", at("gui/advancements/tabs", 160, 92));
    }

    @Test
    void partsStayOnTheirSheetAndInTheirTexture() {
        for (LegacySplitSheets.Sheet sheet : LegacySplitSheets.sheets().values()) {
            for (LegacySplitSheets.Part p : sheet.parts()) {
                assertTrue(p.x() >= 0 && p.y() >= 0 && p.x() + p.w() <= sheet.width() && p.y() + p.h() <= sheet.height(), sheet.path() + " " + p);
                assertTrue(p.sx() >= 0 && p.sy() >= 0 && p.sx() + p.sw() <= p.width() && p.sy() + p.sh() <= p.height(), sheet.path() + " " + p);
            }
        }
    }

    @Test
    void aSeeThroughPartKeepsWhatIsBelowIt() throws IOException {
        LegacySplitSheets.Sheet sheet = LegacySplitSheets.sheets().get("gui/accessibility");
        byte[] png = LegacySplitSheets.compose(sheet, name -> name.contains("icon/") ? solid(15, 15, 0) : solid(200, 20, 0xFF123456));
        assertEquals(0xFF123456, ImageIO.read(new ByteArrayInputStream(png)).getRGB(10, 10));
    }

    @Test
    void theOldTabTileIsDarkDirt() throws IOException {
        int c = ImageIO.read(new ByteArrayInputStream(LegacySplitSheets.darkDirt(solid(16, 16, 0xFF866042)))).getRGB(3, 3);
        assertEquals(0xFF281C13, c);
    }

    @Test
    void aFileAModShipsIsKept() {
        Supplier<byte[]> own = () -> new byte[0];
        String bars = LegacySplitSheets.file("gui/bars");
        Map<String, Supplier<byte[]>> out = new HashMap<>(Map.of(bars, own));
        LegacySplitSheets.contribute(out);
        assertSame(own, out.get(bars));
        assertEquals(LegacySplitSheets.sheets().size() + LegacySplitSheets.MOVED.size() + 1 + 7, out.size());
    }

    @Test
    void everyTextureExistsInTheGameWithItsSize() throws IOException {
        // the game's assets are on the test classpath in the development environment; skip where they are not
        Assumptions.assumeTrue(getClass().getResource("/assets/minecraft/textures/gui/sprites/hud/food_full.png") != null, "no game assets on the classpath");
        List<String> wrong = new ArrayList<>();
        for (LegacySplitSheets.Sheet sheet : LegacySplitSheets.sheets().values()) {
            if (getClass().getResource("/" + LegacySplitSheets.file(sheet.path())) != null) wrong.add("still in the game: " + sheet.path());
            for (LegacySplitSheets.Part p : sheet.parts()) {
                var file = getClass().getResource("/" + LegacySplitSheets.file(p.texture()));
                BufferedImage image = file == null ? null : ImageIO.read(file);
                if (image == null || image.getWidth() != p.width() || image.getHeight() != p.height()) wrong.add(p.texture());
            }
        }
        for (String now : LegacySplitSheets.MOVED.values()) if (getClass().getResource("/" + LegacySplitSheets.file(now)) == null) wrong.add(now);
        assertEquals(List.of(), wrong);
    }
}
