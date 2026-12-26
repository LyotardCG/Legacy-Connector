package org.kylebeep.legacyconnector.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The kept texture classifications: valid for the same textures in a jar translated again, for nothing else. */
class ModernizedTexturesCacheTest {
    @TempDir
    Path dir;

    private String key(String table, boolean skipOres, String... entries) throws IOException {
        Path jar = Files.createTempFile(dir, "mod", ".jar");
        try (var out = new ZipOutputStream(Files.newOutputStream(jar))) {
            for (int i = 0; i < entries.length; i += 2) {
                out.putNextEntry(new ZipEntry(entries[i]));
                out.write(entries[i + 1].getBytes());
                out.closeEntry();
            }
        }
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            return ModernizedTextures.scanKey(TextureModernizer.forTable(table), zip, skipOres);
        }
    }

    @Test
    void theKeyFollowsTheTexturesNotTheJar() throws IOException {
        String a = "assets/mod/textures/blocks/a.png", b = "assets/mod/textures/blocks/b.png";
        String key = key("", true, "mod/A.class", "old", a, "one", b, "two");
        assertNotNull(key);
        assertEquals(key, key("", true, b, "two", a, "one", "mod/A.class", "translated again", "mod/B.class", "new"));
        assertNotEquals(key, key("", true, a, "One", b, "two")); // same size
        assertNotEquals(key, key("", true, a, "one"));
        assertNotEquals(key, key("", true, a, "two", b, "one"));
        assertNotEquals(key, key("", false, a, "one", b, "two"));
        assertNotEquals(key, key("E 00 block/stone 16x16", true, a, "one", b, "two"));
    }

    @Test
    void onlyAWholeFileIsRead() throws IOException {
        Path file = dir.resolve("cache/x.txt");
        assertNull(ModernizedTextures.readHits(file));
        var hits = List.of(new TextureModernizer.Hit("assets/mod/textures/blocks/a.png", TextureModernizer.Kind.EXACT, "block/stone", null),
                new TextureModernizer.Hit("assets/mod/textures/blocks/b.png", TextureModernizer.Kind.BASE, "block/sand", "sand"));
        ModernizedTextures.writeHits(file, hits);
        assertEquals(hits, ModernizedTextures.readHits(file));
        List<String> lines = Files.readAllLines(file);
        Files.write(file, lines.subList(0, 2));
        assertNull(ModernizedTextures.readHits(file));
        Files.write(file, lines.subList(1, 3)); // the format of earlier builds
        assertNull(ModernizedTextures.readHits(file));
        ModernizedTextures.writeHits(file, List.of());
        assertEquals(List.of(), ModernizedTextures.readHits(file));
    }
}
