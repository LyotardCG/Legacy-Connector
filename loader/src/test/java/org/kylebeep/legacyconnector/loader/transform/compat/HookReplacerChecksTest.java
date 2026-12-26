package org.kylebeep.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** One replacement that found no place must not take the hooks of every later class with it. */
class HookReplacerChecksTest {
    private static byte[] manager(String name) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        for (String method : new String[] {"mandatoriesCheck", "registerGroup"}) {
            MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, method, "()V", null, null);
            m.visitCode();
            m.visitTypeInsn(Opcodes.NEW, "java/lang/RuntimeException");
            m.visitInsn(Opcodes.DUP);
            m.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/RuntimeException", "<init>", "()V", false);
            m.visitInsn(Opcodes.ATHROW);
            m.visitMaxs(2, 0);
            m.visitEnd();
        }
        w.visitEnd();
        return w.toByteArray();
    }

    private static void call(byte[] bytes, String method) throws ReflectiveOperationException {
        new ClassLoader(HookReplacerChecksTest.class.getClassLoader()) {
            Class<?> define() {
                return defineClass(null, bytes, 0, bytes.length);
            }
        }.define().getMethod(method).invoke(null);
    }

    @Test
    void theCheckNoLongerThrows() {
        byte[] bytes = manager(HookReplacerChecks.MANAGER);
        assertThrows(InvocationTargetException.class, () -> call(bytes, "mandatoriesCheck"));
        byte[] out = HookReplacerChecks.lenient(bytes);
        assertDoesNotThrow(() -> call(out, "mandatoriesCheck"));
        assertThrows(InvocationTargetException.class, () -> call(out, "registerGroup"), "every other method stays");
    }

    @Test
    void otherClassesAreNotTouched() {
        byte[] bytes = manager("other/HoldersManager");
        assertSame(bytes, HookReplacerChecks.lenient(bytes));
    }
}
