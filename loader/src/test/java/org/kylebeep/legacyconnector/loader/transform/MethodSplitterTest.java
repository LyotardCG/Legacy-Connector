package org.kylebeep.legacyconnector.loader.transform;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodTooLargeException;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A method the translation makes longer than 64 KB is divided and does the same in the same order. */
class MethodSplitterTest {
    private static final int STATEMENTS = 9000;

    private static void add(MethodVisitor mv, Runnable value) {
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        value.run();
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/List", "add", "(Ljava/lang/Object;)Z", true);
        mv.visitInsn(Opcodes.POP);
    }

    /** {@code void run(List out, long n)}: many statements, variables of its own, one variable that is set early and read at the end, one condition. */
    private static ClassNode big() {
        ClassNode node = new ClassNode();
        node.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "big/Recipes", null, "java/lang/Object", null);
        node.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL | Opcodes.ACC_STATIC, "LIST", "Ljava/lang/Object;", null, null).visitEnd();
        MethodVisitor init = node.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(1, 1);
        MethodVisitor mv = node.visitMethod(Opcodes.ACC_PUBLIC, "run", "(Ljava/util/List;J)V", null, null);
        Label first = new Label(), last = new Label(), skip = new Label();
        mv.visitLabel(first);
        mv.visitLdcInsn("kept");
        mv.visitVarInsn(Opcodes.ASTORE, 4);
        for (int i = 0; i < STATEMENTS; i++) {
            Label line = new Label();
            mv.visitLabel(line);
            mv.visitLineNumber(i + 1, line);
            String text = "s" + i;
            if (i % 100 == 7) {
                mv.visitLdcInsn(text);
                mv.visitVarInsn(Opcodes.ASTORE, 5);
                add(mv, () -> mv.visitVarInsn(Opcodes.ALOAD, 5));
            } else if (i % 100 == 8) {
                add(mv, () -> {
                    mv.visitVarInsn(Opcodes.LLOAD, 2);
                    mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Long", "valueOf", "(J)Ljava/lang/Long;", false);
                });
            } else if (i % 5 == 4) {
                add(mv, () -> mv.visitVarInsn(Opcodes.ALOAD, 4)); // read all over the method, before and behind the condition
            } else {
                add(mv, () -> mv.visitLdcInsn(text));
            }
            if (i == STATEMENTS / 20) {
                mv.visitVarInsn(Opcodes.LLOAD, 2);
                mv.visitInsn(Opcodes.LCONST_0);
                mv.visitInsn(Opcodes.LCMP);
                mv.visitJumpInsn(Opcodes.IFEQ, skip);
                add(mv, () -> mv.visitLdcInsn("condition"));
                mv.visitLabel(skip);
                mv.visitFrame(Opcodes.F_FULL, 5, new Object[] {"big/Recipes", "java/util/List", Opcodes.LONG, "java/lang/String", "java/lang/String"}, 0, new Object[0]);
            }
        }
        add(mv, () -> mv.visitVarInsn(Opcodes.ALOAD, 4));
        mv.visitInsn(Opcodes.RETURN);
        mv.visitLabel(last);
        mv.visitLocalVariable("this", "Lbig/Recipes;", null, first, last, 0);
        mv.visitMaxs(4, 6);
        return node;
    }

    private static List<Object> run(byte[] bytes, long n) throws Exception {
        Class<?> type = new ClassLoader(MethodSplitterTest.class.getClassLoader()) {
            Class<?> define() {
                return defineClass("big.Recipes", bytes, 0, bytes.length);
            }
        }.define();
        List<Object> out = new ArrayList<>();
        type.getMethod("run", List.class, long.class).invoke(type.getConstructor().newInstance(), out, n);
        return out;
    }

    @Test
    void aMethodPastTheLimitIsDividedAndRunsInOrder() throws Exception {
        ClassNode plain = big();
        ClassWriter refused = new ClassWriter(0);
        plain.accept(refused);
        assertThrows(MethodTooLargeException.class, refused::toByteArray);

        ClassNode node = big();
        ClassWriter writer = MethodMaximums.writer(node);
        node.accept(writer);
        byte[] bytes = writer.toByteArray();
        assertTrue(node.methods.size() > 2, "parts were made");
        for (long n : new long[] {0, 3}) {
            List<Object> expected = new ArrayList<>();
            for (int i = 0; i < STATEMENTS; i++) {
                expected.add(i % 100 == 8 ? (Object) n : i % 100 != 7 && i % 5 == 4 ? "kept" : "s" + i);
                if (i == STATEMENTS / 20 && n != 0) expected.add("condition");
            }
            expected.add("kept");
            assertEquals(expected, run(bytes, n));
        }
    }

    @Test
    void aMethodWithinTheLimitStaysAsItIs() {
        ClassNode node = new ClassNode();
        new ClassReader(bytesOf(MethodSplitterTest.class)).accept(node, 0);
        int methods = node.methods.size();
        assertEquals(0, MethodSplitter.apply(node));
        assertEquals(methods, node.methods.size());
    }

    private static byte[] bytesOf(Class<?> type) {
        try (var in = type.getResourceAsStream(type.getSimpleName() + ".class")) {
            return in.readAllBytes();
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
