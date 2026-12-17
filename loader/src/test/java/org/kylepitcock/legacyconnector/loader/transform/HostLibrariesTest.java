package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Libraries nested in the host's jars are offered to the coremod pass; the game's own classes are not. */
class HostLibrariesTest {
    private static byte[] jar(String... entries) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (int i = 0; i < entries.length; i += 2) {
                zip.putNextEntry(new ZipEntry(entries[i]));
                zip.write(entries[i + 1].getBytes());
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }

    @Test
    void nestedLibrariesOfTheHostJarAreFound(@TempDir Path dir) throws IOException {
        byte[] nested = jar("com/llamalad7/mixinextras/expression/Expression.class", "expr");
        ByteArrayOutputStream host = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(host)) {
            zip.putNextEntry(new ZipEntry("META-INF/jarjar/mixinextras-neoforge-0.5.5.jar"));
            zip.write(nested);
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("net/neoforged/neoforge/common/NeoForge.class"));
            zip.write(1);
            zip.closeEntry();
        }
        Path neoforge = dir.resolve("neoforge-21.1.258-universal.jar");
        Files.write(neoforge, host.toByteArray());
        List<HostLibraries.Library> found = HostLibraries.discover(List.of(), neoforge);
        assertEquals(1, found.size());
        assertEquals(List.of("com/llamalad7/mixinextras/expression/Expression.class"), found.get(0).classFiles());
        assertArrayEquals("expr".getBytes(), found.get(0).read("com/llamalad7/mixinextras/expression/Expression.class"));
        try (InputStream in = HostLibraries.url("legacyconnector-host:/x.class", "expr".getBytes()).openStream()) {
            assertArrayEquals("expr".getBytes(), in.readAllBytes());
        }
    }

    @Test
    void theGameStaysHidden() {
        assertTrue(HostLibraries.hidden("net/minecraft/world/level/Level.class"));
        assertTrue(HostLibraries.hidden("net/neoforged/neoforge/common/NeoForge.class"));
        assertFalse(HostLibraries.hidden("com/llamalad7/mixinextras/expression/Expression.class"));
    }
}
