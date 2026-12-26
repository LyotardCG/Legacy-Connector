package org.kylebeep.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A union resource becomes a {@code jar:file:} URL into the file that holds it: the jar it is named after, or for a class-only translation
 * the user's jar. One that neither holds keeps its union URL, since a {@code jar:file:} URL to a missing entry cannot be opened.
 */
class ResourceCompatUnionEntryTest {
    @TempDir
    Path dir;

    private static URL union(String spec) throws Exception {
        return new URL(null, spec, new java.net.URLStreamHandler() {
            @Override
            protected java.net.URLConnection openConnection(URL u) {
                throw new UnsupportedOperationException();
            }
        });
    }

    private Path jar(String name, String entry, byte[] data) throws Exception {
        Path folder = Files.createDirectories(dir.resolve("with space"));
        Path jar = folder.resolve(name);
        try (var out = new ZipOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new ZipEntry(entry));
            out.write(data);
            out.closeEntry();
        }
        return jar;
    }

    @Test
    void anEntryTheJarHoldsBecomesAReadableJarUrl() throws Exception {
        byte[] data = {1, 2, 3};
        Path jar = jar("held.jar", "pics/strip.png", data);
        String path = jar.toUri().getRawPath();
        URL converted = ResourceCompat.legacy(union("union:" + path + "%23154!/pics/strip.png"));
        assertEquals("jar:file:" + path + "!/pics/strip.png", converted.toString());
        var connection = converted.openConnection();
        connection.setUseCaches(false); // a cached jar stays open, and Windows cannot delete the temporary folder
        try (var in = connection.getInputStream()) {
            assertArrayEquals(data, in.readAllBytes());
        }
    }

    @Test
    void anEntryFromAnotherLayerKeepsItsUnionUrl() throws Exception {
        Path jar = jar("classes.jar", "Mod.class", new byte[] {0});
        URL union = union("union:" + jar.toUri().getRawPath() + "%23154!/pics/strip.png");
        assertSame(union, ResourceCompat.legacy(union));
    }

    @Test
    void theJarRootStillBecomesAJarUrl() throws Exception {
        Path jar = jar("root.jar", "Mod.class", new byte[] {0});
        String path = jar.toUri().getRawPath();
        assertEquals("jar:file:" + path + "!/", ResourceCompat.legacy(union("union:" + path + "%23154!/")).toString());
    }

    /**
     * A folder entry of the jar, served by the union file system without its trailing slash, becomes a jar URL whose JarFile the mod lists (a
     * 1.7.10 mod listed its recipe folder, a 1.12.2 mod its config folder, and failed on a union URL). A folder without an entry of its own
     * cannot be opened as a jar URL and keeps its union URL.
     */
    @Test
    void aFolderTheJarHoldsBecomesAJarUrl() throws Exception {
        Path folder = Files.createDirectories(dir.resolve("with space"));
        Path jar = folder.resolve("folders.jar");
        try (var out = new ZipOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new ZipEntry("assets/mod/types.d/"));
            out.closeEntry();
            out.putNextEntry(new ZipEntry("assets/mod/types.d/oak.json"));
            out.write(new byte[] {'{', '}'});
            out.closeEntry();
            out.putNextEntry(new ZipEntry("assets/mod/recipes/"));
            out.closeEntry();
            out.putNextEntry(new ZipEntry("assets/mod/recipes/a.recipe"));
            out.write(new byte[] {1});
            out.closeEntry();
        }
        String path = jar.toUri().getRawPath();
        for (String folderName : new String[] {"assets/mod/types.d", "assets/mod/recipes"}) {
            URL converted = ResourceCompat.legacy(union("union:" + path + "%23154!/" + folderName));
            assertEquals("jar:file:" + path + "!/" + folderName, converted.toString());
            var connection = (java.net.JarURLConnection) converted.openConnection();
            connection.setUseCaches(false);
            try (var file = connection.getJarFile()) {
                assertEquals(4, file.size());
            }
        }
        // a folder without an entry of its own is still listed through its jar; one the jar lacks keeps its union URL
        assertEquals("jar:file:" + path + "!/assets/mod", ResourceCompat.legacy(union("union:" + path + "%23154!/assets/mod")).toString());
        URL other = union("union:" + path + "%23154!/assets/mod/models");
        assertSame(other, ResourceCompat.legacy(other));
    }
}
