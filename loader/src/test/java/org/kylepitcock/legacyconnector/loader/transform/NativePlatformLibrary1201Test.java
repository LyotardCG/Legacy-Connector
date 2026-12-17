package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A native mod bundling part of a library the platform ships must not make the platform's other classes of it "absent". */
class NativePlatformLibrary1201Test {
    @TempDir
    Path dir;

    @AfterEach
    void reset() {
        NativeClasses1201.setJars(List.of());
    }

    private static byte[] jar(String... entries) throws Exception {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(b)) {
            for (String e : entries) {
                z.putNextEntry(new ZipEntry(e));
                z.write(new byte[] {(byte) 0xCA, (byte) 0xFE});
                z.closeEntry();
            }
        }
        return b.toByteArray();
    }

    @Test
    void bundledCollectionsDoNotHideThePlatformsLang() throws Exception {
        // a shader mod carries commons-collections4 in a nested jar
        byte[] nested = jar("org/apache/commons/collections4/TrieUtils.class");
        ByteArrayOutputStream outer = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(outer)) {
            z.putNextEntry(new ZipEntry("META-INF/neoforge.mods.toml"));
            z.write("modLoader=\"javafml\"\n".getBytes());
            z.closeEntry();
            z.putNextEntry(new ZipEntry("META-INF/jarjar/glsl.jar"));
            z.write(nested);
            z.closeEntry();
        }
        Path p = Files.write(dir.resolve("shaders.jar"), outer.toByteArray());
        NativeClasses1201.setJars(List.of(p));
        // commons-lang3 is on the loader's class path, as the platform ships it
        assertEquals(Boolean.TRUE, NativeClasses1201.presence("org/apache/commons/lang3/mutable/MutableBoolean"));
        assertFalse(NativeClasses1201.inLibraryPackage("org/apache/commons/lang3/StringUtils"));
        // a class of the bundled library the platform does not have stays judged by the native jar
        assertEquals(Boolean.FALSE, NativeClasses1201.presence("org/apache/commons/collections4/Gone"));
    }
}
