package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/**
 * An ASM4 method visitor whose own {@code super.visitMethodInsn} (4 arguments) the translation sends to the helper it adds to the class
 * ({@code LegacyAsmVisitorApi}, Player API 1.6.4's constructor visitors): the link check must see that helper, or the jar is reported with an
 * unresolved reference to a method of its own class (the offline probe rated Player API 1.6.4 "unresolved" for exactly that).
 */
class AsmVisitorBridgeLinkTest implements Opcodes {
    @TempDir Path temp;
    private static final String VISITOR = "fixture/OldMethodVisitor";
    private static final String MV = "org/objectweb/asm/MethodVisitor";
    private static final String OLD = "(ILjava/lang/String;Ljava/lang/String;Ljava/lang/String;)V";

    private static byte[] visitor() {
        ClassWriter w = new ClassWriter(0);
        w.visit(V1_6, ACC_PUBLIC, VISITOR, null, MV, null);
        var c = w.visitMethod(ACC_PUBLIC, "<init>", "(L" + MV + ";)V", null, null);
        c.visitCode(); c.visitVarInsn(ALOAD, 0); c.visitLdcInsn(ASM4); c.visitVarInsn(ALOAD, 1);
        c.visitMethodInsn(INVOKESPECIAL, MV, "<init>", "(IL" + MV + ";)V", false);
        c.visitInsn(RETURN); c.visitMaxs(3, 2); c.visitEnd();
        var m = w.visitMethod(ACC_PUBLIC, "visitMethodInsn", OLD, null, null);
        m.visitCode(); m.visitVarInsn(ALOAD, 0);
        m.visitVarInsn(ILOAD, 1); m.visitVarInsn(ALOAD, 2); m.visitVarInsn(ALOAD, 3); m.visitVarInsn(ALOAD, 4);
        m.visitMethodInsn(INVOKESPECIAL, MV, "visitMethodInsn", OLD, false);
        m.visitInsn(RETURN); m.visitMaxs(5, 5); m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void theAddedSuperHelperLinks() throws Exception {
        Path path = temp.resolve("visitor.jar");
        try (var out = new JarOutputStream(Files.newOutputStream(path))) {
            out.putNextEntry(new JarEntry(VISITOR + ".class")); out.write(visitor()); out.closeEntry();
        }
        var jar = new LegacyJar(path);
        jar.version = LegacyVersion.V1_7_10;
        var transformer = new LegacyJarTransformer(new ShimIndex(Map.of()), getClass().getClassLoader());
        var result = transformer.transform(jar, temp.resolve("out.jar"), Map.of());
        for (var missing : List.of(result.links.missingLibraryMembers, result.links.missingShimMembers, result.links.ownMissingMembers)) {
            assertTrue(missing.keySet().stream().noneMatch(k -> k.contains("mcc$superMethodInsn")), "unresolved: " + missing.keySet());
        }
        assertEquals(0, result.links.errorCount(), result.links.render());
    }
}
