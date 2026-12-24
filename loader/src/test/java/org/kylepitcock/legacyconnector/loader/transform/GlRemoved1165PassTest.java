package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;

/** Raw OpenGL calls the core profile does not have (GlRemoved1165Pass): routed ones keep their rows, the rest are skipped with valid bytecode. */
class GlRemoved1165PassTest {
    /** The removed functions the ATM 6 jars call (survey 2026-12-20): every one has a row, so the catch-all leaves them to it. */
    private static final List<String> ATM6_CALLED = List.of(
            "org/lwjgl/opengl/GL11\tglBegin\t(I)V", "org/lwjgl/opengl/GL11\tglEnd\t()V",
            "org/lwjgl/opengl/GL11\tglVertex2d\t(DD)V", "org/lwjgl/opengl/GL11\tglVertex2f\t(FF)V",
            "org/lwjgl/opengl/GL11\tglVertex3d\t(DDD)V", "org/lwjgl/opengl/GL11\tglVertex3f\t(FFF)V",
            "org/lwjgl/opengl/GL11\tglTexCoord2f\t(FF)V",
            "org/lwjgl/opengl/GL11\tglGenLists\t(I)I", "org/lwjgl/opengl/GL11\tglNewList\t(II)V", "org/lwjgl/opengl/GL11\tglEndList\t()V",
            "org/lwjgl/opengl/GL11\tglCallList\t(I)V", "org/lwjgl/opengl/GL11\tglDeleteLists\t(II)V",
            "org/lwjgl/opengl/GL11\tglClipPlane\t(ILjava/nio/DoubleBuffer;)V", "org/lwjgl/opengl/GL11\tglLineStipple\t(IS)V",
            "org/lwjgl/opengl/GL11\tglShadeModel\t(I)V",
            "org/lwjgl/opengl/GL11\tglPushAttrib\t(I)V", "org/lwjgl/opengl/GL11\tglPopAttrib\t()V",
            "org/lwjgl/opengl/GL11\tglTexEnvi\t(III)V", "org/lwjgl/opengl/GL11\tglTexEnvf\t(IIF)V", "org/lwjgl/opengl/GL11\tglGetTexEnvi\t(II)I",
            "org/lwjgl/opengl/GL11\tglColor4f\t(FFFF)V", "org/lwjgl/opengl/GL11\tglMatrixMode\t(I)V");

    @Test
    void theFunctionsTheAtm6JarsCallAreRoutedAndTheRestAreCaught() {
        for (String f : ATM6_CALLED) assertFalse(GlRemoved1165Pass.removed().contains(f), "has a row: " + f);
        assertTrue(GlRemoved1165Pass.removed().contains("org/lwjgl/opengl/GL11\tglAccum\t(IF)V"));
        assertTrue(GlRemoved1165Pass.removed().contains("org/lwjgl/opengl/GL11\tglRasterPos3d\t(DDD)V"));
        assertFalse(GlRemoved1165Pass.removed().contains("org/lwjgl/opengl/GL11\tglDrawArrays\t(III)V"), "a core function");
    }

    @Test
    void aCaughtCallDropsItsArgumentsAndAnswersTheDefault() throws Exception {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "test/Draw";
        node.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "draw", "(D)I", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.DLOAD, 0));
        m.instructions.add(new VarInsnNode(Opcodes.DLOAD, 0));
        m.instructions.add(new VarInsnNode(Opcodes.DLOAD, 0));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL11", "glRasterPos3d", "(DDD)V", false));
        m.instructions.add(new InsnNode(Opcodes.ICONST_1));
        m.instructions.add(new InsnNode(Opcodes.ICONST_2));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL11", "glIsList", "(I)Z", false));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new InsnNode(Opcodes.ICONST_1));
        m.instructions.add(new InsnNode(Opcodes.ICONST_2));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL11", "glGetMapd", "(II)D", false));
        m.instructions.add(new InsnNode(Opcodes.POP2));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "org/lwjgl/opengl/GL11", "glRenderMode", "(I)I", false));
        m.instructions.add(new InsnNode(Opcodes.IRETURN));
        m.maxStack = 8;
        m.maxLocals = 2;
        node.methods.add(m);

        // glIsList has a row (display lists) and stays; the other three are caught
        assertEquals(3, GlRemoved1165Pass.apply(node));
        int helpers = 0, gl = 0;
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof MethodInsnNode c && c.owner.equals(GlRemoved1165Pass.HELPER)) helpers++;
            if (in instanceof MethodInsnNode c && c.owner.startsWith("org/lwjgl/")) gl++;
        }
        assertEquals(3, helpers);
        assertEquals(1, gl, "glIsList is left to its row");
        new Analyzer<>(new BasicVerifier()).analyze(node.name, m); // the stack stays consistent
    }
}
