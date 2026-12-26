package org.kylebeep.legacyconnector.fabric.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;

/** A constant added with the constructor of 1.20.1 to an enum whose constructor 1.21.1 changed. */
class EnumExtensionsTest {
    enum Pose {
        STANDING(0, "standing", 2);

        final int id, size;
        final String text;

        Pose(int id, String text, int size) {
            this.id = id;
            this.text = text;
            this.size = size;
        }
    }

    interface Shape {
        int A = 1;
    }

    private static ClassNode node(Class<?> c) throws Exception {
        try (InputStream in = c.getResourceAsStream(c.getName().substring(c.getName().lastIndexOf('.') + 1) + ".class")) {
            ClassNode n = new ClassNode();
            new ClassReader(in).accept(n, 0);
            return n;
        }
    }

    @Test
    void theOldConstructorCallsTheNewOne() throws Exception {
        ClassNode n = node(Pose.class);
        assertTrue(EnumExtensions.fit(n, new Type[] {Type.INT_TYPE}));
        int methods = n.methods.size();
        assertTrue(EnumExtensions.fit(n, new Type[] {Type.INT_TYPE}));
        assertEquals(methods, n.methods.size());
        var make = n.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "make", "()Ljava/lang/Object;", null, null);
        make.visitTypeInsn(Opcodes.NEW, n.name);
        make.visitInsn(Opcodes.DUP);
        make.visitLdcInsn("EATING");
        make.visitIntInsn(Opcodes.BIPUSH, 18);
        make.visitIntInsn(Opcodes.BIPUSH, 7);
        make.visitMethodInsn(Opcodes.INVOKESPECIAL, n.name, "<init>", "(Ljava/lang/String;II)V", false);
        make.visitInsn(Opcodes.ARETURN);
        make.visitMaxs(5, 0);
        ClassWriter w = new ClassWriter(0);
        n.accept(w);
        byte[] b = w.toByteArray();
        Class<?> c = new ClassLoader(null) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                if (name.equals(Pose.class.getName())) return defineClass(name, b, 0, b.length);
                throw new ClassNotFoundException(name);
            }
        }.loadClass(Pose.class.getName());
        var m = c.getMethod("make");
        m.setAccessible(true);
        Enum<?> made = (Enum<?>) m.invoke(null);
        assertEquals("EATING", made.name());
        assertEquals(18, made.ordinal());
        for (Object[] f : new Object[][] {{"id", 18}, {"text", "eating"}, {"size", 7}}) {
            var field = c.getDeclaredField((String) f[0]);
            field.setAccessible(true);
            assertEquals(f[1], field.get(made));
        }
    }

    @Test
    void withoutAConstructorTheConstantsStayAway() throws Exception {
        assertFalse(EnumExtensions.fit(node(Shape.class), new Type[0]));
    }
}
