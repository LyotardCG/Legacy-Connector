package org.kylebeep.legacyconnector.loader.transform;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.McpMappings;
import static org.junit.jupiter.api.Assertions.assertEquals;

class LegacyFieldAccessorRemapTest {
    @Test
    void remapsTypeDescriptorAndReflectiveClassName() {
        var r = new LegacyRemapper(LegacyVersion.V1_12_2, McpMappings.forVersion(LegacyVersion.V1_12_2), null, null);
        assertEquals("org/kylebeep/legacyconnector/compat/jdk/FieldAccessor", r.map("sun/reflect/FieldAccessor"));
        assertEquals("org.kylebeep.legacyconnector.compat.jdk.FieldAccessor", r.mapValue("sun.reflect.FieldAccessor"));
        assertEquals("(Ljava/lang/reflect/Field;Z)Lorg/kylebeep/legacyconnector/compat/jdk/FieldAccessor;",
                r.mapMethodDesc("(Ljava/lang/reflect/Field;Z)Lsun/reflect/FieldAccessor;"));
    }
}
