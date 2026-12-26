package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.McpMappings;

/** Mixin before 0.8 carried ASM under its own package; every mod class that uses it is pointed at the real one. */
class MixinRelocatedAsmRemapTest {
    @Test
    void mixinsAsmCopyIsTheRealAsm() {
        for (LegacyVersion v : new LegacyVersion[] {LegacyVersion.V1_7_10, LegacyVersion.V1_12_2}) {
            LegacyRemapper r = new LegacyRemapper(v, McpMappings.forVersion(v), null, null);
            assertEquals("org/objectweb/asm/tree/ClassNode", r.map("org/spongepowered/asm/lib/tree/ClassNode"), v.id());
            assertEquals("org/spongepowered/asm/mixin/Mixins", r.map("org/spongepowered/asm/mixin/Mixins"), v.id());
        }
    }
}
