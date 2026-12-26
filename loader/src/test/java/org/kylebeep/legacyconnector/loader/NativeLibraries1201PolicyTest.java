package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** libraries.tsv columns and the dependency reading behind the "needs library X" report notes. */
class NativeLibraries1201PolicyTest {
    @Test
    void flagsAreCommaOrSpaceSeparatedAndCaseInsensitive() {
        assertEquals(Set.of("sidebyside", "nativeonly"), NativeLibraries1201.flags("sideBySide, nativeOnly"));
        assertEquals(Set.of(), NativeLibraries1201.flags(""));
    }

    @Test
    void tableCarriesTheFlags() {
        assertFalse(NativeLibraries1201.table().get("citadel").preferSideBySide(), "Citadel has mixins and entity data: a second copy would define them twice (#519)");
        NativeLibraries1201.Library pehkui = NativeLibraries1201.table().get("pehkui");
        assertNotNull(pehkui);
        assertTrue(pehkui.nativeOnly(), "the translated Pehkui cannot start (mixin plugin loads game classes early)");
        assertFalse(NativeLibraries1201.table().get("geckolib").nativeOnly());
    }

    @Test
    void everyRowHasNameAndUrl() {
        for (NativeLibraries1201.Library l : NativeLibraries1201.table().values()) {
            assertFalse(l.name().isBlank(), l.modId());
            assertTrue(l.url().startsWith("https://"), l.modId());
        }
    }

    @Test
    void dependenciesReadMandatoryAndTypeAndSkipThePlatform() {
        String toml = """
                modLoader="javafml"
                [[mods]]
                modId="ownmod"
                [[dependencies.ownmod]]
                modId="forge"
                mandatory=true
                versionRange="[47,)"
                [[dependencies.ownmod]]
                modId="GeckoLib"
                mandatory=true
                versionRange="[4.4,)"
                [[dependencies.ownmod]]
                modId="jei"
                mandatory=false
                [[dependencies.ownmod]]
                modId="curios"
                type="required"
                """;
        Map<String, Boolean> out = new LinkedHashMap<>();
        NativeLibraries1201.parseDependencies(toml, out);
        assertEquals(Map.of("geckolib", true, "jei", false, "curios", true), out);
    }

    /** Architectury's build puts a library into META-INF/jars/, Forge's into META-INF/jarjar/: a copy in either is translated with its mod. */
    @Test
    void aLibraryNestedInEitherFolderKeepsItsOwnApi(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        for (String folder : java.util.List.of("META-INF/jarjar/", "META-INF/jars/")) {
            java.io.ByteArrayOutputStream lib = new java.io.ByteArrayOutputStream();
            try (var z = new java.util.zip.ZipOutputStream(lib)) {
                entry(z, "META-INF/mods.toml", "modLoader=\"javafml\"\n[[mods]]\nmodId=\"architectury\"\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                entry(z, "dev/architectury/networking/NetworkManager.class", new byte[0]);
            }
            java.nio.file.Path mod = dir.resolve(folder.replace('/', '_') + "mod.jar");
            try (var z = new java.util.zip.ZipOutputStream(java.nio.file.Files.newOutputStream(mod))) {
                entry(z, "META-INF/mods.toml", ("modLoader=\"javafml\"\nloaderVersion=\"[47,)\"\n[[mods]]\nmodId=\"ownmod\"\nversion=\"1\"\n[[dependencies.ownmod]]\n"
                        + "modId=\"minecraft\"\nmandatory=true\nversionRange=\"[1.20.1]\"\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
                entry(z, folder + "lib.jar", lib.toByteArray());
            }
            LegacyJar jar = LegacyJarInspector.inspectNested(mod);
            assertNotNull(jar, folder);
            assertEquals(Set.of("dev/architectury/networking/"), NativeLibraries1201.fallbackRoots(java.util.List.of(jar), Set.of()), folder);
            assertEquals(Set.of(), NativeLibraries1201.fallbackRoots(java.util.List.of(jar), Set.of("architectury")), folder);
        }
    }

    private static void entry(java.util.zip.ZipOutputStream z, String name, byte[] data) throws java.io.IOException {
        z.putNextEntry(new java.util.zip.ZipEntry(name));
        z.write(data);
        z.closeEntry();
    }
}
