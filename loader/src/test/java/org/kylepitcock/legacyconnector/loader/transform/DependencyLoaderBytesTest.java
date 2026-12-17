package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/** The coremod class loader runs CodeChickenCore's plugin before translation: its DepLoader.load() must already be empty there. */
class DependencyLoaderBytesTest {

    @Test
    void depLoaderLoadBecomesEmpty() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "codechicken/core/launch/DepLoader", null, "java/lang/Object", null);
        var mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "load", "()V", null, null);
        mv.visitCode();
        mv.visitTypeInsn(Opcodes.NEW, "java/lang/IllegalStateException");
        mv.visitInsn(Opcodes.DUP);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/IllegalStateException", "<init>", "()V", false);
        mv.visitInsn(Opcodes.ATHROW);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        byte[] out = DependencyLoaderStubs.applyToBytes(cw.toByteArray());
        ClassNode node = new ClassNode();
        new ClassReader(out).accept(node, 0);
        assertEquals(1, node.methods.get(0).instructions.size() - countLabels(node));
    }

    private static int countLabels(ClassNode node) {
        int n = 0;
        for (var i : node.methods.get(0).instructions) if (i.getOpcode() < 0) n++;
        return n;
    }

    @Test
    void otherClassesStayAsTheyAre() {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "example/Other", null, "java/lang/Object", null);
        cw.visitEnd();
        byte[] in = cw.toByteArray();
        assertSame(in, DependencyLoaderStubs.applyToBytes(in));
    }
}
