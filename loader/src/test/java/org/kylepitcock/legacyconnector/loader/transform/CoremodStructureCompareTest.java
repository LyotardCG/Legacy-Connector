package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.MethodVisitor;

class CoremodStructureCompareTest {
    private static byte[] clazz(boolean extraCall, boolean extraConstant) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "a/B", null, "java/lang/Object", null);
        if (extraConstant) w.newConst("unused constant that only moves the constant pool");
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "f", "()V", null, null);
        m.visitCode();
        if (extraCall) m.visitMethodInsn(Opcodes.INVOKESTATIC, "mod/Hooks", "h", "()V", false);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 1);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void constantPoolOrderIsNotAChange() {
        assertFalse(LegacyCoreModTransformers.changedStructure(clazz(false, false), clazz(false, true)));
    }

    @Test
    void anInsertedCallIsAChange() {
        assertTrue(LegacyCoreModTransformers.changedStructure(clazz(false, false), clazz(true, false)));
    }
}
