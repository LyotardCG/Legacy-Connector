package org.kylebeep.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ResourceCompatNamesTest {
    @Test
    void assetNamesAreTheTranslatedJars() {
        assertEquals("assets/ic2/sounds/machines/electro_furnace/electrofurnaceloop.ogg",
                ResourceCompat.lowerAssets("assets/ic2/sounds/Machines/Electro Furnace/ElectroFurnaceLoop.ogg"));
        assertEquals("/assets/mod/a_b.txt", ResourceCompat.lowerAssets("/assets/mod/A B.txt"));
        assertNull(ResourceCompat.lowerAssets("assets/mod/plain_name.txt"));
        assertNull(ResourceCompat.lowerAssets("com/example/Some File.txt"));
    }

    /** Files of the old game by class path: the root names up to 1.5.2, assets/minecraft/ from 1.6 on (#721). */
    @Test
    void oldGameFilesAreFoundAtTheirLaterPlace() {
        assertEquals("font/glyph_sizes.bin", ResourceCompat.gamePath("/font/glyph_sizes.bin"));
        assertEquals("textures/font/unicode_page_1f.png", ResourceCompat.gamePath("/font/glyph_1F.png"));
        assertEquals("textures/font/unicode_page_00.png", ResourceCompat.gamePath("font/glyph_00.png"));
        assertEquals("textures/font/ascii.png", ResourceCompat.gamePath("/font/default.png"));
        assertEquals("texts/splashes.txt", ResourceCompat.gamePath("/title/splashes.txt"));
        assertEquals("font/glyph_sizes.bin", ResourceCompat.gamePath("/assets/minecraft/font/glyph_sizes.bin"));
        assertEquals("textures/font/unicode_page_00.png", ResourceCompat.gamePath("assets/minecraft/textures/font/unicode_page_00.png"));
        assertNull(ResourceCompat.gamePath("/assets/somemod/font/glyph_sizes.bin"));
        assertNull(ResourceCompat.gamePath("com/example/font/glyph_00.png"));
        assertNull(ResourceCompat.gamePath("/com/example/picture.png"));
        assertNull(ResourceCompat.gamePath("assets/minecraft/"));
    }

    /** Files old mods read whose content moved or is put together again; a folder or name of the mod's own is none of them. */
    @Test
    void oldRootFilesHaveAPlace() {
        assertEquals("terrain.png", ResourceCompat.gamePath("/terrain.png"));
        assertEquals("gui/items.png", ResourceCompat.gamePath("gui/items.png"));
        assertEquals("font.txt", ResourceCompat.gamePath("/font.txt"));
        assertEquals("texts/end.txt", ResourceCompat.gamePath("/title/win.txt"));
        assertEquals("pack.png", ResourceCompat.gamePath("/pack.png"));
        assertEquals("lang/en_US.lang", ResourceCompat.gamePath("/lang/en_US.lang"));
        assertNull(ResourceCompat.gamePath("/lang/ee3/en_US.properties"));
        assertNull(ResourceCompat.gamePath("/achievement/map.txt"));
    }

    /** The character at place i of font.txt is tile 32 + i of the font image: a mod's font renderer counts on it. */
    @Test
    void theOldCharacterListFollowsTheFontImage() {
        StringBuilder all = new StringBuilder();
        for (String line : ResourceCompat.FONT_TXT.split("\n")) if (!line.startsWith("#")) all.append(line);
        assertEquals(144, all.length());
        assertEquals('A', all.charAt('A' - 32));
        assertEquals('~', all.charAt('~' - 32));
        assertEquals('\u00c7', all.charAt(128 - 32));
        assertEquals('\u00bb', all.charAt(175 - 32));
    }

    @Test
    void onlyTheGamesFontImagesGetTheirOldPixels() {
        org.junit.jupiter.api.Assertions.assertTrue(ResourceCompat.isGameFont("/assets/minecraft/textures/font/ascii.png"));
        org.junit.jupiter.api.Assertions.assertTrue(ResourceCompat.isGameFont("assets/minecraft/textures/font/ascii_sga.png"));
        org.junit.jupiter.api.Assertions.assertFalse(ResourceCompat.isGameFont("assets/somemod/textures/font/ascii.png"));
        org.junit.jupiter.api.Assertions.assertFalse(ResourceCompat.isGameFont("assets/minecraft/textures/gui/icons.png"));
    }

    @Test
    void aFileFromMemoryOpensAsAUrl() throws Exception {
        var url = ResourceCompat.bytesUrl("/font/glyph_sizes.bin", new byte[] {1, 2, 3});
        assertEquals("legacyconnector:/font/glyph_sizes.bin", url.toString());
        try (var in = url.openStream()) {
            org.junit.jupiter.api.Assertions.assertArrayEquals(new byte[] {1, 2, 3}, in.readAllBytes());
        }
    }
}
