package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LegacyApiDonorsTest {
    @TempDir
    Path dir;

    @Test
    void patterns() {
        List<Pattern> p = LegacyApiDonors.parseList("""
                # comment
                com/example/api/**/*.class
                com/example/Mob*.class   # trailing comment
                com/example/ai/*.class
                """).stream().map(LegacyApiDonors::glob).toList();
        assertTrue(LegacyApiDonors.matches(p, "com/example/api/A.class"));
        assertTrue(LegacyApiDonors.matches(p, "com/example/api/deep/er/B$1.class"));
        assertTrue(LegacyApiDonors.matches(p, "com/example/Mob.class"));
        assertTrue(LegacyApiDonors.matches(p, "com/example/MobBoss$AI.class"));
        assertTrue(LegacyApiDonors.matches(p, "com/example/ai/Task.class"));
        assertFalse(LegacyApiDonors.matches(p, "com/example/ai/sub/Task.class"));
        assertFalse(LegacyApiDonors.matches(p, "com/example/Main.class"));
        assertFalse(LegacyApiDonors.matches(p, "com/example/apiX/A.class"));
    }

    private Path jar(String name, Map<String, String> entries) throws IOException {
        Path p = dir.resolve(name);
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(p))) {
            for (var e : entries.entrySet()) {
                out.putNextEntry(new ZipEntry(e.getKey()));
                out.write(e.getValue().getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
            }
        }
        return p;
    }

    @Test
    void mergeAddsListedClassesAndKeepsTheProvidersOwn() throws IOException {
        Path provider = jar("provider.jar", Map.of(
                "META-INF/neoforge.mods.toml", "modId=\"x\"",
                LegacyApiDonors.LIST, "com/example/**",
                "com/example/Own.class", "provider"));
        Path translated = jar("translated.jar", Map.of(
                "META-INF/neoforge.mods.toml", "theirs",
                "com/example/Own.class", "legacy",
                "com/example/api/A.class", "legacy-a",
                "other/Main.class", "main"));
        var donor = new LegacyApiDonors.Donor(provider, "legacy", List.of(LegacyApiDonors.glob("com/example/**")), new LegacyJar(dir.resolve("src.jar")), null);
        Path cache = Files.createDirectories(dir.resolve("cache"));
        Path merged = LegacyApiDonors.merge(donor, translated, cache);
        try (ZipFile z = new ZipFile(merged.toFile())) {
            assertEquals("provider", new String(z.getInputStream(z.getEntry("com/example/Own.class")).readAllBytes(), StandardCharsets.UTF_8));
            assertEquals("legacy-a", new String(z.getInputStream(z.getEntry("com/example/api/A.class")).readAllBytes(), StandardCharsets.UTF_8));
            assertEquals("modId=\"x\"", new String(z.getInputStream(z.getEntry("META-INF/neoforge.mods.toml")).readAllBytes(), StandardCharsets.UTF_8));
            assertNull(z.getEntry("other/Main.class"));
        }
        assertEquals(merged, LegacyApiDonors.merge(donor, translated, cache)); // reused
        assertNotNull(LegacyApiDonors.readList(provider));
        assertNull(LegacyApiDonors.readList(translated));
    }
}
