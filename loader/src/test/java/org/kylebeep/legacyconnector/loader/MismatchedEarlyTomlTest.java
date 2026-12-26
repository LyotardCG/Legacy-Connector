package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

class MismatchedEarlyTomlTest {
    @TempDir Path temp;

    private Path jar(String file, String tomlVersion, String annotationVersion, String infoVersion, String tomlId) throws Exception {
        return jar(file, tomlVersion, annotationVersion, infoVersion, tomlId, "", null);
    }

    private Path jar(String file, String tomlVersion, String annotationVersion, String infoVersion, String tomlId,
                     String extraToml, byte[] modernClass) throws Exception {
        return jar(file, tomlVersion, annotationVersion, infoVersion, tomlId, tomlId, extraToml, modernClass);
    }

    private Path jar(String file, String tomlVersion, String annotationVersion, String infoVersion, String tomlId,
                     String dependencyOwner, String extraToml, byte[] modernClass) throws Exception {
        Path path = temp.resolve(file);
        var cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "example/LegacyMod", null, "java/lang/Object", null);
        var mod = cw.visitAnnotation("Lnet/minecraftforge/fml/common/Mod;", true);
        mod.visit("modid", "example");
        mod.visit("acceptedMinecraftVersions", annotationVersion);
        mod.visitEnd();
        cw.visitEnd();
        try (var zip = new ZipOutputStream(Files.newOutputStream(path))) {
            put(zip, "mcmod.info", ("[{\"modid\":\"example\",\"mcversion\":\"" + infoVersion + "\"}]").getBytes(StandardCharsets.UTF_8));
            String toml = "modLoader=\"javafml\"\nloaderVersion=\"[25,)\"\n[[mods]]\nmodId=\"" + tomlId + "\"\nversion=\"1\"\n"
                    + "[[dependencies." + dependencyOwner + "]]\nmodId=\"minecraft\"\nversionRange=\"[" + tomlVersion + "]\"\n" + extraToml;
            put(zip, "META-INF/mods.toml", toml.getBytes(StandardCharsets.UTF_8));
            put(zip, "example/LegacyMod.class", cw.toByteArray());
            if (modernClass != null) put(zip, "example/ModernMod.class", modernClass);
        }
        return path;
    }

    private static void put(ZipOutputStream zip, String path, byte[] bytes) throws Exception {
        zip.putNextEntry(new ZipEntry(path)); zip.write(bytes); zip.closeEntry();
    }

    /** The toml is believed: not a 1.12 jar, but one of the version the toml names (1.13.2, hosted since stage Y0), or none. */
    private static void assertNot112(LegacyJar result) {
        if (result != null) assertEquals(LegacyVersion.V1_13_2, result.sourceVersion);
    }

    @Test void matchingLegacyEntrypointOverridesStray113Toml() throws Exception {
        var result = LegacyJarInspector.inspect(jar("legacy.jar", "1.13.2", "[1.12.2]", "1.12.2", "example"));
        assertNotNull(result);
        assertEquals(LegacyVersion.V1_12_2, result.version);
        assertEquals("example", result.mods.get(0).legacyId);
    }

    @Test void unrelatedOrModernEvidenceNeverOverridden() throws Exception {
        assertNot112(LegacyJarInspector.inspect(jar("id.jar", "1.13.2", "[1.12.2]", "1.12.2", "other")));
        assertNot112(LegacyJarInspector.inspect(jar("info.jar", "1.13.2", "[1.12.2]", "1.13.2", "example")));
        assertNot112(LegacyJarInspector.inspect(jar("annotation.jar", "1.13.2", "[1.13.2]", "1.12.2", "example")));
        var modern = LegacyJarInspector.inspect(jar("modern.jar", "1.20.1", "[1.12.2]", "1.12.2", "example"));
        assertTrue(modern == null || modern.version == LegacyVersion.V1_20_1);
    }

    @Test void modernEntrypointWinsOverOldFmlCodeInSameJar() throws Exception {
        var cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "example/ModernMod", null, "java/lang/Object", null);
        var mod = cw.visitAnnotation("Lnet/minecraftforge/fml/common/Mod;", true);
        mod.visit("value", "example");
        mod.visitEnd();
        cw.visitEnd();
        assertNot112(LegacyJarInspector.inspect(jar("dual.jar", "1.13.2", "[1.12.2]", "1.12.2", "example", "", cw.toByteArray())));
    }

    @Test void modernLifecycleReferencePreventsLegacyOverride() throws Exception {
        var cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "example/ModernMod", null, "java/lang/Object", null);
        cw.visitField(Opcodes.ACC_PRIVATE, "context", "Lnet/minecraftforge/fml/javafmlmod/FMLJavaModLoadingContext;", null, null).visitEnd();
        cw.visitEnd();
        assertNot112(LegacyJarInspector.inspect(jar("modern-api.jar", "1.13.2", "[1.12.2]", "1.12.2", "example", "", cw.toByteArray())));
    }

    @Test void staleOlderForgeTomlOnA112ModIsLegacy() throws Exception {
        // a 1.14-era template (loader below 47, a range not made for 1.20) next to a 1.12 @Mod of the same id
        var result = LegacyJarInspector.inspect(jar("stale.jar", "1.14.4", "[1.12.2]", "1.12.2", "example"));
        assertNotNull(result);
        assertEquals(LegacyVersion.V1_12_2, result.version);
    }

    @Test void aTemplateUnderTheModsOldIdNeedsCodeOf112() throws Exception {
        // GeckoLib 3 for 1.12.2: [[dependencies.geckolib]] minecraft [1.15,1.16) beside the mod "geckolib3" (#730)
        var cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "example/Proxy", null, "java/lang/Object", null);
        cw.visitField(Opcodes.ACC_PUBLIC, "side", "Lnet/minecraftforge/fml/relauncher/Side;", null, null).visitEnd();
        cw.visitEnd();
        var result = LegacyJarInspector.inspect(jar("renamed.jar", "1.15, 1.16", "[1.12.2]", "${mcversion}", "example", "old", "", cw.toByteArray()));
        assertNotNull(result);
        assertEquals(LegacyVersion.V1_12_2, result.version);
        var believed = LegacyJarInspector.inspect(jar("renamed-only.jar", "1.15, 1.16", "[1.12.2]", "${mcversion}", "example", "old", "", null));
        assertTrue(believed == null || believed.version != LegacyVersion.V1_12_2);
    }

    @Test void unfilledBuildPlaceholdersCountAsAbsent() throws Exception {
        // mcmod.info's "${mcversion}" and an @Mod range left as "${mcversion}" name no version: the 1.12 @Mod still decides
        var result = LegacyJarInspector.inspect(jar("placeholder.jar", "1.14.4", "${mcversion}", "${mcversion}", "example"));
        assertNotNull(result);
        assertEquals(LegacyVersion.V1_12_2, result.version);
    }

    @Test void staleOlderForgeTomlNeedsCorroboration() throws Exception {
        assertNot112(LegacyJarInspector.inspect(jar("stale-info.jar", "1.13.2", "[1.12.2]", "1.13.2", "example")));
        assertNot112(LegacyJarInspector.inspect(jar("stale-annotation.jar", "1.13.2", "[1.13.2]", "1.12.2", "example")));
        assertNot112(LegacyJarInspector.inspect(jar("stale-id.jar", "1.13.2", "[1.12.2]", "1.12.2", "other")));
    }

    @Test void rejectsMultipleModIdsAndCrossOwnedMinecraftDependency() throws Exception {
        String secondMod = "[[mods]]\nmodId=\"other\"\nversion=\"1\"\n";
        assertNot112(LegacyJarInspector.inspect(jar("multimod.jar", "1.13.2", "[1.12.2]", "1.12.2", "example", secondMod, null)));
        String anotherMinecraftRange = "[[dependencies.other]]\nmodId=\"minecraft\"\nversionRange=\"[1.20.1]\"\n";
        assertNot112(LegacyJarInspector.inspect(jar("cross-owner.jar", "1.13.2", "[1.12.2]", "1.12.2", "example", anotherMinecraftRange, null)));
        assertNot112(LegacyJarInspector.inspect(jar("wrong-owner.jar", "1.13.2", "[1.12.2]", "1.12.2", "example", "other", "", null)));
    }
}
