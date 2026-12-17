package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Class evidence of {@link Mc1171Jars} reads real class references ({@link ClassRefs}), not the class file's bytes: a name in a string (a mixin target)
 * is no evidence of the version a jar was built for.
 */
class Mc1171JarsTest {
    private static final String TICK_LIST = "net/minecraft/world/level/TickList";   // removed in 1.18, Mojang-named
    private static final String TAG_KEY = "net/minecraft/tags/TagKey";             // added in 1.18

    @TempDir
    Path dir;

    /** A class that references {@code refs} (class entries: {@code new}) and holds {@code string} only as a string constant, if given. */
    private static byte[] exampleClass(List<String> refs, String string) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "example/Example", null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_STATIC, "make", "()Ljava/lang/Object;", null, null);
        mv.visitCode();
        if (string != null) {
            mv.visitLdcInsn(string);
            mv.visitInsn(Opcodes.POP);
        }
        for (String ref : refs) {
            mv.visitTypeInsn(Opcodes.NEW, ref);
            mv.visitInsn(Opcodes.POP);
        }
        mv.visitInsn(Opcodes.ACONST_NULL);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(1, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private Path jar(String name, byte[] cls) throws IOException {
        Path p = dir.resolve(name);
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(p))) {
            out.putNextEntry(new ZipEntry("example/Example.class"));
            out.write(cls);
            out.closeEntry();
        }
        return p;
    }

    private String evidence(Path jar, String mc, int forgeMajor) throws IOException {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            return Mc1171Jars.evidence(zip, jar, mc, forgeMajor);
        }
    }

    private static String classEvidence(Path jar) throws IOException {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            return Mc1171Jars.classEvidence(zip);
        }
    }

    @Test
    void newerNamesInStringsDoNotRejectAForge37Jar() throws IOException {
        // a mixin of a 1.17.1 jar may name a 1.18+ class as its target (a string): still a 1.17.1 jar
        Path stringOnly = jar("a.jar", exampleClass(List.of(TICK_LIST), "Lnet/minecraft/tags/TagKey;location"));
        assertNotNull(evidence(stringOnly, null, 37));
        // a real reference to 1.18 API is evidence of a later jar
        Path real = jar("b.jar", exampleClass(List.of(TICK_LIST, TAG_KEY), null));
        assertNull(evidence(real, null, 37));
    }

    @Test
    void classEvidenceCountsOnlyReferences() throws IOException {
        // no Forge range: the classes decide. A 1.17-only class referenced, a 1.18 one only named in a string
        Path stringOnly = jar("c.jar", exampleClass(List.of(TICK_LIST), TAG_KEY));
        assertTrue(evidence(stringOnly, null, -1).contains("TickList"));
        Path real = jar("d.jar", exampleClass(List.of(TICK_LIST, TAG_KEY), null));
        assertNull(classEvidence(real));
        // the 1.17-only class itself named in a string only is no evidence either
        Path removedInString = jar("e.jar", exampleClass(List.of("java/lang/StringBuilder"), TICK_LIST));
        assertNull(classEvidence(removedInString));
    }

    @Test
    void classRefsReadsOwnDescriptorsButNotStrings() {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "example/Own", null, "java/lang/Object", null);
        cw.visitField(Opcodes.ACC_PUBLIC, "tag", "L" + TAG_KEY + ";", null, null).visitEnd();
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_STATIC, "s", "()Ljava/lang/String;", null, null);
        mv.visitCode();
        mv.visitLdcInsn("net/minecraft/world/level/Level");
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(1, 0);
        mv.visitEnd();
        cw.visitEnd();
        String refs = ClassRefs.of(cw.toByteArray());
        assertTrue(refs.contains(TAG_KEY), refs);
        assertFalse(refs.contains("net/minecraft/world/level/Level"), refs);
        // a class file ASM cannot read: its bytes, as before
        assertEquals("not a class", ClassRefs.of("not a class".getBytes(java.nio.charset.StandardCharsets.ISO_8859_1)));
    }
}
