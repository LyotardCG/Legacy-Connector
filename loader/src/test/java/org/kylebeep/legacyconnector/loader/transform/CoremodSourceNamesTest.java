package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;

/**
 * A coremod of a source version hosted as 1.12.2 must not be told it runs obfuscated: Render Player API 1.9.4 then wrote {@code buh.a(Lbtv;)Z}
 * (1.9.4's RenderPlayer.addLayer) into {@code realAddLayer}, which the 1.12.2 notch table read as ParticleTotem (VerifyError at world load, issue 704).
 */
class CoremodSourceNamesTest {
    private static LegacyJar jar(LegacyVersion source) {
        LegacyJar j = new LegacyJar(Path.of("x.jar"));
        j.version = LegacyVersion.V1_12_2;
        j.sourceVersion = source;
        return j;
    }

    @Test
    void sourceVersionsOn1122GetMcpNames() {
        for (LegacyVersion v : new LegacyVersion[] {LegacyVersion.V1_11_2, LegacyVersion.V1_10_2, LegacyVersion.V1_9_4, LegacyVersion.V1_8_9}) {
            assertFalse(LegacyCoreModTransformers.obfuscatedNames(jar(v), SourceCoremodNames.Kind.OTHER), v.id());
        }
    }

    @Test
    void nativeJarsStayObfuscated() {
        assertTrue(LegacyCoreModTransformers.obfuscatedNames(jar(null), SourceCoremodNames.Kind.OTHER));
        assertTrue(LegacyCoreModTransformers.obfuscatedNames(jar(LegacyVersion.V1_12_2), SourceCoremodNames.Kind.OTHER));
    }

    /** 1.7.2 is hosted as 1.7.10: only a coremod that writes 1.7.2's obfuscated names is kept from it. */
    @Test
    void a172CoremodIsToldTheTruthUnlessItWritesNotchNames() {
        LegacyJar j = jar(LegacyVersion.V1_7_2);
        j.version = LegacyVersion.V1_7_10;
        assertTrue(LegacyCoreModTransformers.obfuscatedNames(j, SourceCoremodNames.Kind.OTHER));
        assertTrue(LegacyCoreModTransformers.obfuscatedNames(j, SourceCoremodNames.Kind.SRG_ID));
        assertFalse(LegacyCoreModTransformers.obfuscatedNames(j, SourceCoremodNames.Kind.NOTCH));
    }
}
