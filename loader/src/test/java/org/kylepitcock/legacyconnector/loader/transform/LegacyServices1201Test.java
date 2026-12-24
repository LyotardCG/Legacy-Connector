package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.kylepitcock.legacyconnector.loader.LegacyJarInspector;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;

/** A ModLauncher service jar without mod metadata is a 1.20.1 game library whose services the runtime runs; any jar with metadata is not one. */
class LegacyServices1201Test {
    @TempDir
    Path dir;

    private Path jar(String name, String fmlModType, Map<String, String> files) throws Exception {
        Path p = dir.resolve(name);
        Manifest m = new Manifest();
        m.getMainAttributes().putValue("Manifest-Version", "1.0");
        if (fmlModType != null) m.getMainAttributes().putValue("FMLModType", fmlModType);
        try (OutputStream os = Files.newOutputStream(p); JarOutputStream jos = new JarOutputStream(os, m)) {
            for (var e : files.entrySet()) {
                jos.putNextEntry(new ZipEntry(e.getKey()));
                jos.write(e.getValue().getBytes(StandardCharsets.UTF_8));
                jos.closeEntry();
            }
        }
        return p;
    }

    private static final String SERVICE = LegacyServices1201.SERVICE_FILE;

    @Test
    void aServiceJarWithoutMetadataListsItsServices() throws Exception {
        Path p = jar("plugin.jar", null, Map.of(SERVICE, "# comment\nm.plugin.Service\nm.plugin.Missing\n", "m/plugin/Service.class", "x"));
        try (ZipFile z = new ZipFile(p.toFile())) {
            assertEquals(List.of("m.plugin.Service"), LegacyServices1201.services(z), "a provider the jar does not hold is left out");
        }
        LegacyJar jar = LegacyJarInspector.inspect(p);
        assertNotNull(jar);
        assertEquals(LegacyVersion.V1_20_1, jar.version);
        assertEquals(List.of("m.plugin.Service"), jar.transformationServices);
        assertEquals(0, jar.mods.size());
    }

    @Test
    void jarsWithMetadataOrATypeAreNotServiceJars() throws Exception {
        Path toml = jar("mod.jar", null, Map.of(SERVICE, "m.S\n", "m/S.class", "x", "META-INF/mods.toml", "modLoader=\"javafml\""));
        Path typed = jar("lib.jar", "LIBRARY", Map.of(SERVICE, "m.S\n", "m/S.class", "x"));
        Path plain = jar("plain.jar", null, Map.of("m/S.class", "x"));
        for (Path p : List.of(toml, typed, plain)) {
            try (ZipFile z = new ZipFile(p.toFile())) {
                assertEquals(List.of(), LegacyServices1201.services(z), p.getFileName().toString());
            }
        }
        assertNull(LegacyJarInspector.inspect(typed));
    }
}
