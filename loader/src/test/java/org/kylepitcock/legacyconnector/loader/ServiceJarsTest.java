package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Jars without mod metadata that the inspector meets in a Forge 1.16-1.20.1 pack: a NeoForge library (its own NeoForge FML services) is never ours;
 * a ModLauncher service jar goes by its manifest id, so the engine list can skip a launch-time one (MixinBootstrap, SerializationIsBad).
 */
class ServiceJarsTest {

    private static Path jar(Path dir, String name, Map<String, String> entries) throws Exception {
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
    void aJarWithNeoForgeFmlServicesIsNotALegacyMod(@TempDir Path dir) throws Exception {
        // a multi-version library: a 1.12 core plugin and a 1.16 language provider beside its NeoForge language loader
        Path p = jar(dir, "multiversion.jar", Map.of(
                "META-INF/MANIFEST.MF", "Manifest-Version: 1.0\nFMLCorePlugin: example.legacy.CorePlugin\n",
                "mcmod.info", "[{\"modid\":\"example\",\"mcversion\":\"1.12.2\"}]",
                "META-INF/services/net.minecraftforge.forgespi.language.IModLanguageProvider", "example.forge.Provider\n",
                "META-INF/services/net.neoforged.neoforgespi.language.IModLanguageLoader", "example.neoforge.Loader\n"));
        assertNull(LegacyJarInspector.inspect(p));
        for (String service : LegacyJarInspector.NEOFORGE_SPI_SERVICES) {
            Path q = jar(dir, "one-" + Math.abs(service.hashCode()) + ".jar", Map.of(
                    "META-INF/MANIFEST.MF", "Manifest-Version: 1.0\nFMLCorePlugin: example.legacy.CorePlugin\n",
                    service, "example.neoforge.Service\n"));
            assertNull(LegacyJarInspector.inspect(q), service);
        }
    }

    @Test
    void aForge116LanguageProviderAloneIsStillInspected(@TempDir Path dir) throws Exception {
        // only Forge's own provider service: not a NeoForge library (the locator claims it as a Forge language provider)
        Path p = jar(dir, "forgeonly.jar", Map.of(
                "META-INF/MANIFEST.MF", "Manifest-Version: 1.0\nFMLCorePlugin: example.legacy.CorePlugin\n",
                "META-INF/services/net.minecraftforge.forgespi.language.IModLanguageProvider", "example.forge.Provider\n"));
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(p.toFile())) {
            assertEquals(false, LegacyJarInspector.neoForgeSpiServices(zip));
        }
    }

    @Test
    void launchTimeServiceJarsAreEngineModsByTheirManifestId(@TempDir Path dir) throws Exception {
        Path bootstrap = jar(dir, "_MixinBootstrap.jar", Map.of(
                "META-INF/MANIFEST.MF", "Manifest-Version: 1.0\nAutomatic-Module-Name: mixinbootstrap\nTweakClass: org.spongepowered.asm.launch.MixinTweaker\n",
                "META-INF/services/cpw.mods.modlauncher.api.ITransformationService", "example.mixin.MixinTransformationService\n",
                "example/mixin/MixinTransformationService.class", "x"));
        LegacyJar b = LegacyJarInspector.inspect(bootstrap);
        assertNotNull(b);
        assertEquals("mixinbootstrap", b.serviceId);
        assertNotNull(LibraryBridges.obsoleteReason(b));

        Path sib = jar(dir, "sib.jar", Map.of(
                "META-INF/MANIFEST.MF", "Manifest-Version: 1.0\nImplementation-Title: serializationisbad\nFMLCorePlugin: example.sib.CoreMod\n",
                "META-INF/services/cpw.mods.modlauncher.api.ITransformationService", "example.sib.TransformationService\n",
                "example/sib/TransformationService.class", "x"));
        LegacyJar s = LegacyJarInspector.inspect(sib);
        assertNotNull(s);
        assertEquals("serializationisbad", s.serviceId);
        assertNotNull(LibraryBridges.obsoleteReason(s));

        // a service jar not on the list keeps running its service
        Path other = jar(dir, "other.jar", Map.of(
                "META-INF/MANIFEST.MF", "Manifest-Version: 1.0\nAutomatic-Module-Name: somelibrary\n",
                "META-INF/services/cpw.mods.modlauncher.api.ITransformationService", "example.other.Service\n",
                "example/other/Service.class", "x"));
        LegacyJar o = LegacyJarInspector.inspect(other);
        assertNotNull(o);
        assertNull(LibraryBridges.obsoleteReason(o));
    }
}
