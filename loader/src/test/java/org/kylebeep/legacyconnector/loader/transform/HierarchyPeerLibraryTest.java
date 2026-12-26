package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** Another jar's bundled copy of a library the game ships must not decide what the library's classes have. */
class HierarchyPeerLibraryTest {
    /** The host's libraries: every class of {@code names}, with a method {@code host()}. */
    private static ClassLoader host(String... names) {
        return new ClassLoader(null) {
            @Override
            public InputStream getResourceAsStream(String resource) {
                for (String name : names) {
                    if (!resource.equals(name + ".class")) continue;
                    ClassWriter w = new ClassWriter(0);
                    w.visit(Opcodes.V21, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, name, null, "java/lang/Object", null);
                    w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "host", "()V", null, null).visitEnd();
                    w.visitEnd();
                    return new ByteArrayInputStream(w.toByteArray());
                }
                return null;
            }
        };
    }

    private static ClassInfo copy(String name) {
        return new ClassInfo(name, "java/lang/Object", List.of(), Opcodes.ACC_PUBLIC);
    }

    @Test
    void theHostsLibraryWinsOverAPeersCopy() {
        // names no other test loads: the library cache is shared
        for (String name : new String[] {"org/spongepowered/asm/launch/PeerTestA", "org/openjdk/nashorn/api/PeerTestB", "org/joml/PeerTestC", "com/sun/jna/PeerTestD"}) {
            Hierarchy h = new Hierarchy(new ShimIndex(Map.of()), host(name), Map.of(name, copy(name)), LegacyVersion.V1_12_2);
            assertEquals(Hierarchy.Lookup.FOUND, h.resolveMethod(name, "host", "()V"), name);
        }
    }

    @Test
    void aCopyTheHostDoesNotHaveIsUsed() {
        String name = "org/spongepowered/asm/launch/PeerTestOnlyThere";
        ClassInfo copy = copy(name);
        Hierarchy h = new Hierarchy(new ShimIndex(Map.of()), host(), Map.of(name, copy), LegacyVersion.V1_12_2);
        assertSame(copy, h.find(name));
    }
}
