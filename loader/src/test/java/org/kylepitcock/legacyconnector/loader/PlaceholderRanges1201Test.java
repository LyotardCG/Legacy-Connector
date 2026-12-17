package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A Forge jar built without expanding its version placeholders still shows its version through the loader version it needs (Forge 47: 1.20.1). */
class PlaceholderRanges1201Test {
    @Test
    void unexpandedMinecraftRangeFallsThroughToTheLoaderVersion(@TempDir Path dir) throws Exception {
        Path jar = dir.resolve("placeholders.jar");
        String toml = """
                modLoader="javafml"
                loaderVersion="[47,)"
                license="MIT"
                [[mods]]
                modId="placeholders"
                version="${file.jarVersion}"
                [[dependencies.placeholders]]
                modId="forge"
                mandatory=true
                versionRange="${forge_version_range}"
                ordering="NONE"
                side="BOTH"
                [[dependencies.placeholders]]
                modId="minecraft"
                mandatory=true
                versionRange="${minecraft_version_range}"
                ordering="NONE"
                side="BOTH"
                """;
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(jar))) {
            z.putNextEntry(new ZipEntry("META-INF/mods.toml"));
            z.write(toml.getBytes(StandardCharsets.UTF_8));
            z.closeEntry();
            z.putNextEntry(new ZipEntry("test/placeholders/Main.class"));
            z.write(new byte[] {(byte) 0xCA, (byte) 0xFE, (byte) 0xBA, (byte) 0xBE});
            z.closeEntry();
        }
        LegacyJar inspected = LegacyJarInspector.inspect(jar);
        assertNotNull(inspected);
        assertEquals(LegacyVersion.V1_20_1, inspected.version);
        assertTrue(inspected.versionEvidence.contains("Forge 47"), inspected.versionEvidence);
    }
}
