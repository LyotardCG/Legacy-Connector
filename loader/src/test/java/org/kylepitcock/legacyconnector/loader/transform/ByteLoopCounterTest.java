package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** {@link ByteLoopCounter}: a byte loop counter bounded by 127 ends instead of wrapping forever. */
class ByteLoopCounterTest implements Opcodes {
    /**
     * {@code static int count(int high) { int n = 0; for (byte y = 120; y <= high; y++) { n++; if (n > 1000) return -1; } return n; }}
     * (the escape keeps the unchanged class from hanging the test)
     */
    private static ClassNode loop(String name) {
        ClassNode node = new ClassNode();
        node.visit(V1_8, ACC_PUBLIC, name, null, "java/lang/Object", null);
        MethodNode m = (MethodNode) node.visitMethod(ACC_PUBLIC | ACC_STATIC, "count", "(I)I", null, null);
        Label header = new Label(), end = new Label(), body = new Label();
        m.visitInsn(ICONST_0); m.visitVarInsn(ISTORE, 1);
        m.visitIntInsn(BIPUSH, 120); m.visitVarInsn(ISTORE, 2);
        m.visitLabel(header);
        m.visitVarInsn(ILOAD, 2); m.visitVarInsn(ILOAD, 0); m.visitJumpInsn(IF_ICMPGT, end);
        m.visitLabel(body);
        m.visitIincInsn(1, 1);
        m.visitVarInsn(ILOAD, 1); m.visitIntInsn(SIPUSH, 1000);
        Label ok = new Label(); m.visitJumpInsn(IF_ICMPLE, ok); m.visitInsn(ICONST_M1); m.visitInsn(IRETURN); m.visitLabel(ok);
        m.visitVarInsn(ILOAD, 2); m.visitInsn(ICONST_1); m.visitInsn(IADD); m.visitInsn(I2B); m.visitVarInsn(ISTORE, 2);
        m.visitJumpInsn(GOTO, header);
        m.visitLabel(end);
        m.visitVarInsn(ILOAD, 1); m.visitInsn(IRETURN);
        m.visitMaxs(2, 3);
        node.visitEnd();
        return node;
    }

    private static int run(ClassNode node, int high) throws Exception {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        node.accept(w);
        byte[] bytes = w.toByteArray();
        Class<?> c = new ClassLoader(ByteLoopCounterTest.class.getClassLoader()) {
            Class<?> define() { return defineClass(node.name.replace('/', '.'), bytes, 0, bytes.length); }
        }.define();
        Method count = c.getMethod("count", int.class);
        return (int) count.invoke(null, high);
    }

    @Test
    void aByteCounterBoundedBy127EndsAtTheBound() throws Exception {
        ClassNode original = loop("BytesOriginal");
        assertEquals(-1, run(original, 127), "the original byte counter wraps past 127 and never meets the bound");
        ClassNode widened = loop("BytesWidened");
        assertEquals(1, ByteLoopCounter.apply(widened));
        assertEquals(8, run(widened, 127), "120..127");
        assertEquals(3, run(widened, 122), "below 128 the loop counts as before");
    }

    @Test
    void aByteNarrowingOutsideALoopStepIsKept() {
        ClassNode node = new ClassNode();
        node.visit(V1_8, ACC_PUBLIC, "Packed", null, "java/lang/Object", null);
        MethodNode m = (MethodNode) node.visitMethod(ACC_PUBLIC | ACC_STATIC, "next", "(I)I", null, null);
        m.visitVarInsn(ILOAD, 0); m.visitInsn(ICONST_1); m.visitInsn(IADD); m.visitInsn(I2B); m.visitVarInsn(ISTORE, 0);
        m.visitVarInsn(ILOAD, 0); m.visitInsn(IRETURN);
        m.visitMaxs(2, 1);
        assertEquals(0, ByteLoopCounter.apply(node), "a rolling byte a mod wraps on purpose keeps its narrowing");
    }
}
