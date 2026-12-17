package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LegacyApiProvidersTest {
    @TempDir Path dir;

    private Path nativeJar(String name, String toml) throws Exception {
        Path p = dir.resolve(name);
        try (OutputStream out = Files.newOutputStream(p); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("META-INF/neoforge.mods.toml"));
            zip.write(toml.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return p;
    }

    private static LegacyJar legacy(String id) {
        LegacyJar j = new LegacyJar(Path.of(id + ".jar"));
        LegacyModDecl m = new LegacyModDecl();
        m.legacyId = id;
        j.mods.add(m);
        return j;
    }

    private static final String PROVIDER = "modId=\"api\"\n[modproperties.api]\nlegacyconnector-legacy-api-for = \"Example\"\n";

    @Test
    void aProviderNamesTheLegacyModItStandsInFor() throws Exception {
        assertEquals("Example", LegacyApiProviders.providedFor(nativeJar("p.jar", PROVIDER)));
        assertNull(LegacyApiProviders.providedFor(nativeJar("plain.jar", "modId=\"plain\"\n")));
    }

    @Test
    void theProviderStaysOutWhenTheRealLegacyModIsHosted() throws Exception {
        Path provider = nativeJar("p.jar", PROVIDER);
        Path plain = nativeJar("plain.jar", "modId=\"plain\"\n");
        List<Path> natives = new ArrayList<>(List.of(provider, plain));
        List<Path> claimed = new ArrayList<>();
        // the legacy id is matched case-insensitively (1.7.10 ids are often capitalised, 1.12.2 ones are lower case)
        LegacyApiProviders.standDown(List.of(legacy("example")), natives, claimed::add);
        assertEquals(List.of(plain), natives);
        assertEquals(List.of(provider), claimed);
        assertTrue(LegacyApiProviders.keptOut(provider));
        assertFalse(LegacyApiProviders.keptOut(plain));
    }

    private static final String SUCCESSOR_PROVIDER = "[[mods]]\nmodId=\"lib_api\"\n[modproperties.lib_api]\n"
            + "legacyconnector-legacy-api-for = \"Lib\"\nlegacyconnector-legacy-api-successors = \"NewLib, otherlib\"\n";

    @Test
    void aNativeModOfTheSameIdReplacesTheLegacyModSoTheProviderStays() throws Exception {
        // a native port that kept the legacy mod id: the legacy jar only lends its classes, the provider must stay
        Path provider = nativeJar("p.jar", "[[mods]]\nmodId=\"lib_api\"\n[modproperties.lib_api]\nlegacyconnector-legacy-api-for = \"Lib\"\n");
        Path port = nativeJar("port.jar", "[[mods]]\nmodId=\"lib\"\n");
        List<Path> natives = new ArrayList<>(List.of(provider, port));
        LegacyApiProviders.standDown(List.of(legacy("Lib")), natives, p -> { throw new AssertionError("claimed " + p); });
        assertEquals(List.of(provider, port), natives);
        assertFalse(LegacyApiProviders.keptOut(provider));
    }

    @Test
    void aSuccessorTheProviderNamesReplacesTheLegacyMod() throws Exception {
        Path provider = nativeJar("p.jar", SUCCESSOR_PROVIDER);
        Path successor = nativeJar("new.jar", "[[mods]]\nmodId=\"otherlib\"\n");
        List<Path> natives = new ArrayList<>(List.of(provider, successor));
        LegacyApiProviders.standDown(List.of(legacy("lib")), natives, p -> { throw new AssertionError("claimed " + p); });
        assertEquals(List.of(provider, successor), natives);
        assertFalse(LegacyApiProviders.keptOut(provider));
    }

    @Test
    void withoutTheSuccessorInstalledTheProviderStandsDown() throws Exception {
        Path provider = nativeJar("p.jar", SUCCESSOR_PROVIDER);
        // only declared as a dependency, not a [[mods]] entry: not an installed successor
        Path unrelated = nativeJar("u.jar", "[[mods]]\nmodId=\"unrelated\"\n[[dependencies.unrelated]]\nmodId=\"newlib\"\n");
        List<Path> natives = new ArrayList<>(List.of(provider, unrelated));
        List<Path> claimed = new ArrayList<>();
        LegacyApiProviders.standDown(List.of(legacy("lib")), natives, claimed::add);
        assertEquals(List.of(unrelated), natives);
        assertEquals(List.of(provider), claimed);
        assertTrue(LegacyApiProviders.keptOut(provider));
    }

    @Test
    void successorNamesAreReadCaseInsensitively() {
        assertEquals(java.util.Set.of("newlib", "otherlib"), LegacyApiProviders.successorsOf(SUCCESSOR_PROVIDER));
        assertEquals(java.util.Set.of(), LegacyApiProviders.successorsOf("modId=\"x\"\n"));
    }

    @Test
    void withoutTheRealLegacyModTheProviderLoads() throws Exception {
        Path provider = nativeJar("p.jar", PROVIDER);
        List<Path> natives = new ArrayList<>(List.of(provider));
        LegacyApiProviders.standDown(List.of(legacy("other")), natives, p -> { throw new AssertionError("claimed " + p); });
        assertEquals(List.of(provider), natives);
        assertFalse(LegacyApiProviders.keptOut(provider));
    }
}
