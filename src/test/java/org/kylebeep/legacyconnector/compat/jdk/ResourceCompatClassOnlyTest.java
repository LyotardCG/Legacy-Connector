package org.kylebeep.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.IOException;
import java.net.JarURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.core.TranslatedJars;
import org.kylebeep.legacyconnector.core.flags.Flags;

/**
 * With the class-only cache a mod's unchanged files are in the user's jar, and the union URL names the translated one. A mod that branches on
 * the URL's scheme ({@code file}, {@code jar}, anything else is an error) must get a jar URL that opens and lists its files, whichever way it
 * asks. In 0.6.2 such a file kept its {@code union:} URL.
 */
class ResourceCompatClassOnlyTest {
    @TempDir
    Path dir;
    private Path original;
    private String translated;

    private static void zip(Path file, Map<String, String> entries) throws IOException {
        Files.createDirectories(file.getParent());
        try (var out = new ZipOutputStream(Files.newOutputStream(file))) {
            for (var e : entries.entrySet()) {
                out.putNextEntry(new ZipEntry(e.getKey()));
                out.write(e.getValue().getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
            }
        }
    }

    @BeforeEach
    void install() throws Exception {
        original = dir.resolve("my mods/mod.jar");
        Map<String, String> files = new LinkedHashMap<>();
        files.put("assets/mod/.root", "");
        files.put("assets/mod/data/a.json", "{}");
        files.put("assets/mod/data/b c.json", "[]");
        files.put("assets/Mod/Sounds/Horn.ogg", "ogg");
        files.put("dropped.txt", "x");
        zip(original, files);
        Path jar = dir.resolve("cache dir/mod.jar");
        zip(jar, Map.of("mod/Mod.class", "class", "assets/mod/lang/en_us.json", "{}", "assets/mod/data/", "", TranslatedJars.INDEX,
                "legacyconnector-original-files\t2\n0\t0\tassets/mod/.root\n0\t2\tassets/mod/data/a.json\n0\t2\tassets/mod/data/b c.json\n"
                        + "0\t3\tassets/mod/sounds/horn.ogg\tassets/Mod/Sounds/Horn.ogg\n"));
        translated = jar.toUri().getRawPath();
        Flags.OVERLAY_ORIGINALS.set(jar.toAbsolutePath().normalize() + "\t" + original.toAbsolutePath().normalize() + "\n");
        TranslatedJars.forget();
    }

    @AfterEach
    void reset() {
        Flags.OVERLAY_ORIGINALS.clear();
        TranslatedJars.forget();
    }

    private URL union(String entry) throws Exception {
        return new URL(null, "union:" + translated + "%23154!/" + entry, new java.net.URLStreamHandler() {
            @Override
            protected java.net.URLConnection openConnection(URL u) throws IOException {
                throw new IOException("union");
            }
        });
    }

    private String inOriginal(String entry) {
        return "jar:file:" + original.toUri().getRawPath() + "!/" + entry;
    }

    private static String read(URL url) throws IOException {
        var connection = url.openConnection();
        connection.setUseCaches(false); // a cached jar stays open, and Windows cannot delete the temporary folder
        try (var in = connection.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** A mod's own code: the scheme decides how the folder beside a marker file is opened. */
    @Test
    void aMarkerFilesUriOpensAsAFileSystemThatListsItsNeighbours() throws Exception {
        URI uri = ResourceCompat.legacy(union("assets/mod/.root")).toURI();
        assertEquals("jar", uri.getScheme());
        try {
            FileSystems.getFileSystem(uri);
            throw new AssertionError("open already");
        } catch (FileSystemNotFoundException expected) {
            // the mod opens it then
        }
        try (FileSystem fs = ModJarFiles.newFileSystem(uri, Collections.emptyMap()); var list = Files.list(fs.getPath("/assets/mod/data"))) {
            assertEquals(List.of("a.json", "b c.json"), list.map(p -> p.getFileName().toString()).sorted().toList());
            assertSame(fs, FileSystems.getFileSystem(uri));
            assertEquals("/assets/mod/.root", Paths.get(uri).toString());
        }
    }

    @Test
    void unchangedFilesOpenFromTheUsersJar() throws Exception {
        assertEquals("{}", read(ResourceCompat.legacy(union("assets/mod/data/a.json"))));
        URL spaced = ResourceCompat.legacy(union("assets/mod/data/b%20c.json"));
        assertEquals(inOriginal("assets/mod/data/b%20c.json"), spaced.toString());
        assertEquals("[]", read(spaced));
        URL renamed = ResourceCompat.legacy(union("assets/mod/sounds/horn.ogg"));
        assertEquals(inOriginal("assets/Mod/Sounds/Horn.ogg"), renamed.toString());
        assertEquals("ogg", read(renamed));
    }

    @Test
    void aFolderIsListedThroughItsJarConnection() throws Exception {
        assertEquals(inOriginal("assets/Mod/Sounds"), ResourceCompat.legacy(union("assets/mod/sounds")).toString());
        // the translated jar holds only the folder's own entry, the files are in the user's jar
        URL folder = ResourceCompat.legacy(union("assets/mod/data"));
        assertEquals(inOriginal("assets/mod/data"), folder.toString());
        URL file = ResourceCompat.legacy(union("assets/mod/data/a.json"));
        var connection = (JarURLConnection) file.openConnection();
        connection.setUseCaches(false);
        try (var jar = connection.getJarFile()) {
            assertEquals(new TreeSet<>(List.of("assets/mod/data/a.json", "assets/mod/data/b c.json")),
                    jar.stream().map(ZipEntry::getName).filter(n -> n.startsWith("assets/mod/data/")).collect(Collectors.toCollection(TreeSet::new)));
        }
    }

    @Test
    void whatTheTranslationHoldsStaysThereAndWhatItDroppedStaysHidden() throws Exception {
        assertEquals("jar:file:" + translated + "!/assets/mod/lang/en_us.json",
                ResourceCompat.legacy(union("assets/mod/lang/en_us.json")).toString());
        assertEquals("jar:file:" + translated + "!/mod/Mod.class", ResourceCompat.legacy(union("mod/Mod.class")).toString());
        URL dropped = union("dropped.txt");
        assertSame(dropped, ResourceCompat.legacy(dropped));
    }

    @Test
    void everyLookupAnswersTheSameUrl() throws Exception {
        URL union = union("assets/mod/.root");
        ClassLoader loader = new ClassLoader(null) {
            @Override
            public URL getResource(String name) {
                return name.equals("assets/mod/.root") ? union : null;
            }

            @Override
            public Enumeration<URL> getResources(String name) {
                return Collections.enumeration(List.of(union));
            }
        };
        assertEquals(inOriginal("assets/mod/.root"), ResourceCompat.getResource(loader, "assets/mod/.root").toString());
        assertEquals(inOriginal("assets/mod/.root"), ResourceCompat.getResources(loader, "assets/mod/.root").nextElement().toString());
        // getResources reads the URL through the JDK's shared jar; Windows cannot delete the temporary folder while that is open
        ((JarURLConnection) new URL(inOriginal("assets/mod/.root")).openConnection()).getJarFile().close();
    }
}
