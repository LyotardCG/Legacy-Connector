package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The engine-only mods table ({@code engine-mods.tsv}) drives both the loader's skip list and the compatibility site's "engine" status. */
class EngineModsTest {
    private static LegacyJar jar(LegacyVersion version, String... ids) {
        LegacyJar j = new LegacyJar(Path.of("mod.jar"));
        j.version = version;
        for (String id : ids) {
            LegacyModDecl m = new LegacyModDecl();
            m.legacyId = id;
            j.mods.add(m);
        }
        return j;
    }

    @Test
    void anEngineModAModRequiresIsHostedAsALibraryWithoutItsPatches() {
        // a coremod whose mod is the plugin's mod container (no @Mod class): on the list by its mcmod.info id
        LegacyJar engine = jar(LegacyVersion.V1_12_2);
        engine.containerModIds.add("randompatches");
        engine.coreModClass = "example.core.Plugin";
        assertNotNull(LibraryBridges.obsoleteReason(engine));
        engine.accessTransformer = "example_at.cfg";
        engine.mixinConfigs = "mixins.example.json";
        LegacyJar alone = jar(LegacyVersion.V1_12_2, "fastcraft");
        LegacyJar dependent = jar(LegacyVersion.V1_12_2, "portals");
        dependent.mods.get(0).dependencies = "required-after:randompatches@[1.0,);before:other;after:fastcraft";
        try {
            var hosted = LibraryBridges.hostEngineLibraries(java.util.List.of(engine, alone, dependent));
            assertEquals(java.util.List.of(engine), hosted);
            assertNull(LibraryBridges.obsoleteReason(engine));
            assertNull(engine.coreModClass);
            assertNull(engine.accessTransformer);
            assertNull(engine.mixinConfigs);
            assertTrue(engine.notes.get(engine.notes.size() - 1).contains("coremod example.core.Plugin"));
            // an optional ordering (after:) does not pull an engine mod in
            assertNotNull(LibraryBridges.obsoleteReason(alone));
            // without a dependent the engine mod is skipped as before
            LegacyJar again = jar(LegacyVersion.V1_12_2);
            again.containerModIds.add("randompatches");
            again.coreModClass = "example.core.Plugin";
            assertTrue(LibraryBridges.hostEngineLibraries(java.util.List.of(again)).isEmpty());
            assertNotNull(LibraryBridges.obsoleteReason(again));
        } finally {
            LibraryBridges.hostEngineLibraries(java.util.List.of());
        }
    }

    private static Path jarWith(Path dir, String file, String... classes) throws java.io.IOException {
        Path jar = dir.resolve(file);
        try (var out = new java.util.zip.ZipOutputStream(java.nio.file.Files.newOutputStream(jar))) {
            for (String c : classes) {
                out.putNextEntry(new java.util.zip.ZipEntry(c + ".class"));
                out.write(new byte[] {(byte) 0xCA, (byte) 0xFE, (byte) 0xBA, (byte) 0xBE});
                out.closeEntry();
            }
        }
        return jar;
    }

    /**
     * ATM9's Oculus (engine-listed, a renderer port) is required by another mod, so it was hosted as a library; native Iris in the mods folder holds the
     * same packages, and the module layer refused the game ("Modules iris and oculus export package ..."). With a native jar holding one of its packages
     * the engine mod is not hosted: it stays skipped, the dependency counts as satisfied, and the dependent mod's calls reach the native classes.
     */
    @Test
    void anEngineModWhoseNativeBuildHoldsItsPackagesIsNotHosted(@org.junit.jupiter.api.io.TempDir Path dir) throws Exception {
        Path nativeJar = jarWith(dir, "native-iris.jar", "net/irisshaders/iris/api/v0/IrisApi", "net/irisshaders/iris/Iris");
        LegacyJar engine = jar(LegacyVersion.V1_20_1, "oculus");
        engine.path = jarWith(dir, "oculus.jar", "net/irisshaders/iris/api/v0/IrisApi", "net/irisshaders/iris/compat/Only");
        engine.mixinConfigs = "mixins.oculus.json";
        LegacyJar dependent = jar(LegacyVersion.V1_20_1, "addon");
        dependent.mods.get(0).dependencies = "required-after:oculus";
        try {
            org.kylepitcock.legacyconnector.loader.transform.NativeClasses1201.setJars(java.util.List.of(nativeJar));
            assertTrue(LibraryBridges.hostEngineLibraries(java.util.List.of(engine, dependent)).isEmpty());
            assertNotNull(LibraryBridges.obsoleteReason(engine), "still skipped");
            assertTrue(LibraryBridges.obsoleteIds().contains("oculus"), "the dependency counts as satisfied");
            assertTrue(engine.notes.get(engine.notes.size() - 1).contains("net.irisshaders.iris"), engine.notes.toString());
            // without the native build it is hosted as before
            org.kylepitcock.legacyconnector.loader.transform.NativeClasses1201.setJars(java.util.List.of());
            assertEquals(java.util.List.of(engine), LibraryBridges.hostEngineLibraries(java.util.List.of(engine, dependent)));
        } finally {
            org.kylepitcock.legacyconnector.loader.transform.NativeClasses1201.setJars(java.util.List.of());
            LibraryBridges.hostEngineLibraries(java.util.List.of());
        }
    }

    @Test
    void tableIsWellFormed() {
        var table = LibraryBridges.engineMods();
        assertTrue(table.size() > 60);
        Set<String> known = Set.of("b1.7.3", "1.2.5", "1.4.7", "1.5.2", "1.6.4", "1.7.10", "1.12.2", "1.16.5", "1.18.2", "1.19.2", "1.20.1");
        for (var e : table.values()) {
            assertFalse(e.versions().isEmpty(), e.id());
            assertTrue(known.containsAll(e.versions()), e.id() + " " + e.versions());
            assertFalse(e.reason().isBlank(), e.id());
            assertEquals(e.id(), e.id().toLowerCase(java.util.Locale.ROOT));
        }
        assertTrue(LibraryBridges.obsoleteIds().contains("fastcraft"));
    }

    @Test
    void oldEntriesKeepSkippingAndKeepTheirReason() {
        assertEquals("1.7.10 performance patches; not applicable to 1.21.1", LibraryBridges.obsoleteReason(jar(LegacyVersion.V1_7_10, "FastCraft")));
        assertNotNull(LibraryBridges.obsoleteReason(jar(LegacyVersion.V1_12_2, "foamfix")));
        assertNotNull(LibraryBridges.obsoleteReason(jar(LegacyVersion.V1_12_2, "gnetum")));
        assertNotNull(LibraryBridges.obsoleteReason(jar(LegacyVersion.V1_12_2, "fastquit")));
    }

    @Test
    void engineModsOf1201AreSkippedOnlyOnThatVersion() {
        assertNotNull(LibraryBridges.obsoleteReason(jar(LegacyVersion.V1_20_1, "embeddium")));
        assertNotNull(LibraryBridges.obsoleteReason(jar(LegacyVersion.V1_20_1, "oculus")));
        // a 1.7.10 mod that happens to use the id is not an engine mod of 1.20.1
        assertNull(LibraryBridges.obsoleteReason(jar(LegacyVersion.V1_7_10, "embeddium")));
        // every mod of the jar must be on the list
        assertNull(LibraryBridges.obsoleteReason(jar(LegacyVersion.V1_20_1, "embeddium", "somethingelse")));
    }

    @Test
    void aShaderEngineAndItsAddOnAreBothSkippedAndItsSettingsCarryOverToTheNativeReplacement(@org.junit.jupiter.api.io.TempDir Path dir) throws Exception {
        // Colorwheel requires Oculus: with Colorwheel on the list too, Oculus is no longer hosted as a library (its mixins off, its classes half set up)
        LegacyJar oculus = jar(LegacyVersion.V1_20_1, "oculus");
        LegacyJar fork = jar(LegacyVersion.V1_20_1, "oculus");
        LegacyJar addOn = jar(LegacyVersion.V1_20_1, "colorwheel");
        addOn.mods.get(0).dependencies = "required-after:oculus";
        try {
            assertTrue(LibraryBridges.hostEngineLibraries(java.util.List.of(oculus, fork, addOn)).isEmpty());
            assertNotNull(LibraryBridges.obsoleteReason(oculus));
            assertNotNull(LibraryBridges.obsoleteReason(addOn));
            Path config = dir.resolve("config");
            java.nio.file.Files.createDirectories(config);
            java.nio.file.Files.writeString(config.resolve("oculus.properties"), "shaderPack=Pack.zip\nenableShaders=true\n");
            var all = java.util.List.of(oculus, fork, addOn);
            // without the native Iris nothing is written
            assertTrue(LibraryBridges.carryEngineConfigs(all, config, Set.of("sodium")).isEmpty());
            assertFalse(java.nio.file.Files.exists(config.resolve("iris.properties")));
            // with it the settings are copied once (two jars of the id), and an existing iris.properties is never overwritten
            assertEquals(1, LibraryBridges.carryEngineConfigs(all, config, Set.of("iris")).size());
            assertEquals("shaderPack=Pack.zip\nenableShaders=true\n", java.nio.file.Files.readString(config.resolve("iris.properties")));
            java.nio.file.Files.writeString(config.resolve("iris.properties"), "shaderPack=Own.zip\n");
            assertTrue(LibraryBridges.carryEngineConfigs(all, config, Set.of("iris")).isEmpty());
            assertEquals("shaderPack=Own.zip\n", java.nio.file.Files.readString(config.resolve("iris.properties")));
        } finally {
            LibraryBridges.hostEngineLibraries(java.util.List.of());
        }
    }

    @Test
    void clientConveniencesAreNotEngineMods() {
        for (String id : new String[] {"inventorytweaks", "journeymap", "custommainmenu", "mousetweaks", "ctm", "xaerominimap"}) {
            assertNull(LibraryBridges.engineMods().get(id), id);
        }
    }
}
