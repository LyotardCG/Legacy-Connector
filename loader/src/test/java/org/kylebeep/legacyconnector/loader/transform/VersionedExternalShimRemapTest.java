package org.kylebeep.legacyconnector.loader.transform;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.McpMappings;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VersionedExternalShimRemapTest {
    @Test
    void remapsExternalApiWhenExactVersionedShimExists() {
        String legacyName = "vazkii/patchouli/common/util/ItemStackUtil";
        String shimName = "legacyconnector/v1_12_2/" + legacyName;
        ShimIndex index = new ShimIndex(Map.of(shimName,
                new ClassInfo(shimName, "java/lang/Object", List.of(), 0x0001)));
        LegacyRemapper remapper = new LegacyRemapper(LegacyVersion.V1_12_2,
                McpMappings.forVersion(LegacyVersion.V1_12_2), index, null);

        assertEquals(shimName, remapper.map(legacyName));
    }

    @Test
    void locallyOwnedClassWinsOverSameNamedShim() {
        String legacyName = "codechicken/lib/util/Copyable";
        String shimName = "legacyconnector/v1_12_2/" + legacyName;
        ShimIndex index = new ShimIndex(Map.of(shimName,
                new ClassInfo(shimName, "java/lang/Object", List.of(), 0x0001)));
        LegacyRemapper remapper = new LegacyRemapper(LegacyVersion.V1_12_2,
                McpMappings.forVersion(LegacyVersion.V1_12_2), index, null);
        remapper.localClasses(List.of(legacyName));

        assertEquals(legacyName, remapper.map(legacyName));
    }

    /** LWJGL 2's sync objects and debug callbacks have shims for 1.12.2; the OpenGL classes LWJGL 3 kept as they were stay the game's. */
    @Test
    void lwjgl2SyncObjectsAndDebugCallbacksGoToTheShim() {
        LegacyRemapper remapper = new LegacyRemapper(LegacyVersion.V1_12_2,
                McpMappings.forVersion(LegacyVersion.V1_12_2), new ShimIndex(Map.of()), null);
        for (String name : List.of("GL32", "GLSync", "ARBSync", "ARBDebugOutput", "ARBDebugOutputCallback", "ARBDebugOutputCallback$Handler",
                "AMDDebugOutput", "AMDDebugOutputCallback", "KHRDebug", "GL43")) {
            assertEquals("legacyconnector/v1_12_2/org/lwjgl/opengl/" + name, remapper.map("org/lwjgl/opengl/" + name));
        }
        assertEquals("org/lwjgl/opengl/GL30", remapper.map("org/lwjgl/opengl/GL30"));
    }
}
