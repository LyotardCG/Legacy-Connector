package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Which native mods count as installed: a mod another one only names as a dependency does not. */
class NativeModIdsTest {
    @TempDir Path mods;

    @Test
    void dependenciesAreNotInstalledMods() throws IOException {
        byte[] nested = zip(Map.of("META-INF/neoforge.mods.toml", toml("carried", "alsoabsent")));
        Files.write(mods.resolve("a.jar"), zip(Map.of("META-INF/neoforge.mods.toml", toml("present", "absent"), "META-INF/jarjar/carried.jar", nested)));
        assertEquals(Set.of("present", "carried"), new TreeSet<>(LibraryBridges.modernModIds(mods)));
    }

    private static byte[] toml(String id, String optional) {
        return ("modLoader=\"javafml\"\n[[mods]]\nmodId = \"" + id + "\"\n[[dependencies." + id + "]]\n    modId = \"" + optional + "\"\n    type = \"optional\"\n")
                .getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] zip(Map<String, byte[]> files) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream((OutputStream) out)) {
            for (var e : files.entrySet()) {
                zip.putNextEntry(new ZipEntry(e.getKey()));
                zip.write(e.getValue());
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }
}
