package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A legacy Forge/FML release jar in the mods folder is the platform the layer stands in for, never hosted as a mod. */
class LegacyPlatformJarTest {
    private static Path zip(Path dir, String name, String... entries) throws Exception {
        Path p = dir.resolve(name);
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(p))) {
            for (String e : entries) {
                out.putNextEntry(new ZipEntry(e));
                out.write(e.endsWith(".properties") ? "fmlbuild.major.number=4\n".getBytes(StandardCharsets.UTF_8) : new byte[] {(byte) 0xCA, (byte) 0xFE});
                out.closeEntry();
            }
        }
        return p;
    }

    @Test
    void forgeUniversalJarsAreThePlatform(@TempDir Path dir) throws Exception {
        Path old = zip(dir, "forge-1.4.7-universal.zip", "fmlversion.properties", "cpw/mods/fml/common/Loader.class",
                "net/minecraftforge/common/ForgeVersion.class");
        Path late = zip(dir, "forge-1.12.2-universal.jar", "fmlversion.properties", "net/minecraftforge/fml/common/Loader.class");
        try (ZipFile a = new ZipFile(old.toFile()); ZipFile b = new ZipFile(late.toFile())) {
            assertTrue(LegacyJarInspector.legacyPlatformJar(a));
            assertTrue(LegacyJarInspector.legacyPlatformJar(b));
        }
        assertNull(LegacyJarInspector.inspect(old), "a Forge release jar is not inspected as a legacy mod");
    }

    @Test
    void modsThatShipOnePartAreNotThePlatform(@TempDir Path dir) throws Exception {
        // a mod bundling a copy of FML's Loader (a partial library copy) or a stray version file stays a mod candidate
        Path loaderCopy = zip(dir, "a.jar", "cpw/mods/fml/common/Loader.class", "mcmod.info");
        Path versionFile = zip(dir, "b.jar", "fmlversion.properties", "mcmod.info");
        try (ZipFile a = new ZipFile(loaderCopy.toFile()); ZipFile b = new ZipFile(versionFile.toFile())) {
            assertFalse(LegacyJarInspector.legacyPlatformJar(a));
            assertFalse(LegacyJarInspector.legacyPlatformJar(b));
        }
    }
}
