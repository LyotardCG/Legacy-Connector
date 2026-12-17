package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylepitcock.legacyconnector.loader.shim.ClassInfo;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;
import org.kylepitcock.legacyconnector.loader.transform.LegacyJarTransformer;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/**
 * A 1.7.10 mod set holding the real CodeChickenLib while the shim also has a copy of it: the peer scan of a jar that returns a library type
 * must keep the real type (ProjectRed's TSwitchPacket$class.getWriteStreamOf returned the shim MCDataOutput in the scan, so its callers were
 * linked to a descriptor the real jar does not have: NoSuchMethodError, the mixed library mapping).
 */
class PeerScanRealLibraryTest {
    @TempDir Path temp;
    private static final String LIB = "example/lib/Stream";
    private static final String USER = "example/mod/User";

    private static byte[] lib() {
        var w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE, LIB, null, "java/lang/Object", null);
        w.visitEnd();
        return w.toByteArray();
    }

    private static byte[] user() {
        var w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, USER, null, "java/lang/Object", null);
        var m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "stream", "()L" + LIB + ";", null, null);
        m.visitCode(); m.visitInsn(Opcodes.ACONST_NULL); m.visitInsn(Opcodes.ARETURN); m.visitMaxs(1, 0); m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private LegacyJar jar(String file, String cls, byte[] bytes) throws Exception {
        Path p = temp.resolve(file);
        try (var out = new JarOutputStream(Files.newOutputStream(p))) {
            out.putNextEntry(new JarEntry(cls + ".class")); out.write(bytes); out.closeEntry();
        }
        var j = new LegacyJar(p);
        j.version = LegacyVersion.V1_7_10;
        return j;
    }

    @Test
    void realLibraryTypeSurvivesInPeerSignatures() throws Exception {
        String shimName = "legacyconnector/v1_7_10/" + LIB;
        var shim = new ClassInfo(shimName, "java/lang/Object", List.of(), Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT);
        var transformer = new LegacyJarTransformer(new ShimIndex(Map.of(shimName, shim)), getClass().getClassLoader());
        var peers = LegacyModLocator.scanPeers(transformer, List.of(jar("lib.jar", LIB, lib()), jar("user.jar", USER, user())),
                LegacyVersion.V1_7_10, List.of());
        ClassInfo user = peers.get(USER);
        assertNotNull(user);
        assertTrue(user.hasMethod("stream", "()L" + LIB + ";"), "the real library type must stay, not the shim copy");
        assertFalse(user.hasMethod("stream", "()L" + shimName + ";"));
    }
}
