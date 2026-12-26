package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Zips wrapped in a single top-level folder are repacked without the wrapper and unpacked for mods that list files on disk. */
class UnwrapRootFolderTest {
    private static byte[] zip(Map<String, byte[]> files) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream out = new ZipOutputStream(bytes)) {
            for (var e : files.entrySet()) {
                out.putNextEntry(new ZipEntry(e.getKey()));
                if (e.getValue() != null) out.write(e.getValue());
                out.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    @Test
    void wrappedZipProducesUnwrappedJarAndSourceDirectory(@TempDir Path temp) throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("mymod/", null);
        entries.put("mymod/assets/", null);
        entries.put("mymod/mcmod.info", "[{\"modid\":\"mymod\"}]".getBytes(StandardCharsets.UTF_8));
        entries.put("mymod/assets/mymod/helicopters/heli.txt", "name=TestHeli".getBytes(StandardCharsets.UTF_8));
        entries.put("mymod/mymod/Main.class", new byte[] {1, 2, 3});
        Path archive = temp.resolve("MyMod.zip");
        Files.write(archive, zip(entries));

        Path nested = temp.resolve("nested");
        Path[] result = LegacyModLocator.unwrapRootFolder(archive, nested);
        assertNotNull(result);
        assertTrue(Files.isRegularFile(result[0]));
        assertTrue(Files.isDirectory(result[1]));
        assertEquals("name=TestHeli", Files.readString(result[1].resolve("assets/mymod/helicopters/heli.txt")));
        try (ZipFile zf = new ZipFile(result[0].toFile())) {
            assertNotNull(zf.getEntry("mcmod.info"));
            assertNotNull(zf.getEntry("assets/mymod/helicopters/heli.txt"));
            assertNotNull(zf.getEntry("mymod/Main.class"));
        }

        // Second call hits the stamp cache without rewriting.
        Path[] cached = LegacyModLocator.unwrapRootFolder(archive, nested);
        assertNotNull(cached);
        assertEquals(result[0], cached[0]);
        assertEquals(result[1], cached[1]);
    }

    @Test
    void flatZipIsNotUnwrapped(@TempDir Path temp) throws IOException {
        Path archive = temp.resolve("Flat.zip");
        Files.write(archive, zip(Map.of("mcmod.info", "[]".getBytes(StandardCharsets.UTF_8))));
        assertNull(LegacyModLocator.unwrapRootFolder(archive, temp.resolve("nested")));
    }

    @Test
    void wrappedJarWithManifestProducesUnwrappedJarAndSourceDirectory(@TempDir Path temp) throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("META-INF/", null);
        entries.put("META-INF/MANIFEST.MF", "Manifest-Version: 1.0\r\n".getBytes(StandardCharsets.UTF_8));
        entries.put("mymod/", null);
        entries.put("mymod/mcmod.info", "[{\"modid\":\"mymod\"}]".getBytes(StandardCharsets.UTF_8));
        entries.put("mymod/assets/", null);
        entries.put("mymod/assets/mymod/data.txt", "ok".getBytes(StandardCharsets.UTF_8));
        entries.put("mymod/mymod/Main.class", new byte[] {1, 2, 3});
        Path archive = temp.resolve("MyMod.jar");
        Files.write(archive, zip(entries));

        Path[] result = LegacyModLocator.unwrapRootFolder(archive, temp.resolve("nested"));
        assertNotNull(result);
        assertTrue(Files.isRegularFile(result[0]));
        assertTrue(Files.isDirectory(result[1]));
        assertEquals("ok", Files.readString(result[1].resolve("assets/mymod/data.txt")));
        try (ZipFile zf = new ZipFile(result[0].toFile())) {
            assertNotNull(zf.getEntry("mcmod.info"));
            assertNotNull(zf.getEntry("assets/mymod/data.txt"));
            assertNotNull(zf.getEntry("mymod/Main.class"));
        }
    }

    private static byte[] emptyClass(String name) {
        org.objectweb.asm.ClassWriter cw = new org.objectweb.asm.ClassWriter(0);
        cw.visit(org.objectweb.asm.Opcodes.V1_6, org.objectweb.asm.Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        cw.visitEnd();
        return cw.toByteArray();
    }

    /** The ModLoader era's "copy the contents of this folder into minecraft.jar", with a readme beside the folder. */
    @Test
    void classesInAFolderTheirNamesDoNotSayAreMovedToTheRoot(@TempDir Path temp) throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("minecraft/", null);
        entries.put("readme.txt", "outer".getBytes(StandardCharsets.UTF_8));
        entries.put("minecraft/mod_X.class", emptyClass("mod_X"));
        entries.put("minecraft/pkg/Helper.class", emptyClass("pkg/Helper"));
        entries.put("minecraft/gui/x.png", new byte[] {1});
        Path archive = temp.resolve("X.zip");
        Files.write(archive, zip(entries));

        Path[] result = LegacyModLocator.unwrapRootFolder(archive, temp.resolve("nested"));
        assertNotNull(result);
        try (ZipFile zf = new ZipFile(result[0].toFile())) {
            assertNotNull(zf.getEntry("mod_X.class"));
            assertNotNull(zf.getEntry("pkg/Helper.class"));
            assertNotNull(zf.getEntry("gui/x.png"));
            assertNotNull(zf.getEntry("readme.txt"));
            assertNull(zf.getEntry("minecraft/mod_X.class"));
        }
    }

    @Test
    void packagedClassesAndTwoBuildsSideBySideStayAsTheyAre(@TempDir Path temp) throws IOException {
        Path normal = temp.resolve("Normal.jar");
        Files.write(normal, zip(Map.of("pkg/Main.class", emptyClass("pkg/Main"))));
        assertNull(LegacyModLocator.unwrapRootFolder(normal, temp.resolve("nested")));

        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("client/mod_X.class", emptyClass("mod_X"));
        entries.put("server/mod_X.class", emptyClass("mod_X"));
        Path both = temp.resolve("Both.zip");
        Files.write(both, zip(entries));
        assertNull(LegacyModLocator.unwrapRootFolder(both, temp.resolve("nested")));
    }

    @Test
    void regularNeoForgeJarWithMetaInfModsTomlIsNotUnwrapped(@TempDir Path temp) throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("META-INF/neoforge.mods.toml", "modLoader=\"javafml\"".getBytes(StandardCharsets.UTF_8));
        entries.put("mymod/assets/", null);
        Path archive = temp.resolve("ModernMod.jar");
        Files.write(archive, zip(entries));

        assertNull(LegacyModLocator.unwrapRootFolder(archive, temp.resolve("nested")));
    }

    /** A jar mod in mods/1.0 used to be passed over without a word. */
    @Test
    void anArchiveWithoutAModInAnEarlyFolderIsReported(@TempDir Path temp) throws IOException {
        Path axes = temp.resolve("Axes.zip"), pictures = temp.resolve("Pictures.zip");
        Files.write(axes, zip(Map.of("zzzz.class", new byte[] {1})));
        Files.write(pictures, zip(Map.of("a.png", new byte[] {1})));
        String line = McEarlyJars.jarModLine(axes, "1.0");
        assertNotNull(line);
        assertTrue(line.startsWith("Axes.zip: no ModLoader or Forge mod in it"), line);
        assertNull(McEarlyJars.jarModLine(pictures, "1.0"));
        assertNull(McEarlyJars.jarModLine(axes, "1.7.10"));
        assertNull(McEarlyJars.jarModLine(axes, "mods"));
    }
}
