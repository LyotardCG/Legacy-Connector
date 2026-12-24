package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.ClassNode;

class LegacyAsmVisitorApiTest implements Opcodes {
    record Example(int value) {}

    private static byte[] visitor() {
        ClassWriter w = new ClassWriter(0);
        w.visit(V1_8, ACC_PUBLIC, "fixture/OldVisitor", null, "org/objectweb/asm/ClassVisitor", null);
        MethodVisitor m = w.visitMethod(ACC_PUBLIC, "<init>", "(Lorg/objectweb/asm/ClassVisitor;)V", null, null);
        m.visitCode(); m.visitVarInsn(ALOAD, 0); m.visitLdcInsn(ASM5); m.visitVarInsn(ALOAD, 1);
        m.visitMethodInsn(INVOKESPECIAL, "org/objectweb/asm/ClassVisitor", "<init>", "(ILorg/objectweb/asm/ClassVisitor;)V", false);
        m.visitInsn(RETURN); m.visitMaxs(3, 2); m.visitEnd(); w.visitEnd();
        return w.toByteArray();
    }

    private static ClassVisitor instantiate(byte[] bytes) throws Exception {
        class FixtureLoader extends ClassLoader {
            FixtureLoader() { super(LegacyAsmVisitorApiTest.class.getClassLoader()); }
            Class<?> define() { return defineClass("fixture.OldVisitor", bytes, 0, bytes.length); }
        }
        return (ClassVisitor) new FixtureLoader().define().getConstructor(ClassVisitor.class).newInstance(new ClassWriter(0));
    }

    @Test void forwardsRecordsAndModulesThroughOldVisitors() throws Exception {
        byte[] record = new ClassReader(Example.class.getName()).b;
        ClassWriter moduleWriter = new ClassWriter(0);
        moduleWriter.visit(V9, ACC_MODULE, "module-info", null, null, null);
        moduleWriter.visitModule("fixture", 0, null).visitEnd(); moduleWriter.visitEnd();
        byte[] module = moduleWriter.toByteArray();
        assertThrows(UnsupportedOperationException.class, () -> new ClassReader(record).accept(instantiate(visitor()), 0));
        assertThrows(UnsupportedOperationException.class, () -> new ClassReader(module).accept(instantiate(visitor()), 0));
        ClassNode runtime = new ClassNode();
        new ClassReader(visitor()).accept(runtime, 0);
        assertTrue(LegacyAsmVisitorApi.upgrade(runtime));
        assertFalse(LegacyAsmVisitorApi.upgrade(runtime));
        ClassWriter runtimeWriter = new ClassWriter(0);
        runtime.accept(runtimeWriter);
        assertDoesNotThrow(() -> new ClassReader(record).accept(instantiate(runtimeWriter.toByteArray()), 0));
        byte[] upgraded = LegacyAsmVisitorApi.upgrade(visitor());
        assertDoesNotThrow(() -> new ClassReader(record).accept(instantiate(upgraded), 0));
        assertDoesNotThrow(() -> new ClassReader(module).accept(instantiate(upgraded), 0));
    }

    /** {@code new ClassVisitor(ASM5, cv) { ... }}: the anonymous class takes the level as a constructor argument (CallProxy and others). */
    private static byte[] anonymousVisitor() {
        ClassWriter w = new ClassWriter(0);
        w.visit(V1_8, 0, "fixture/OldVisitor", null, "org/objectweb/asm/ClassVisitor", null);
        MethodVisitor m = w.visitMethod(ACC_PUBLIC, "<init>", "(ILorg/objectweb/asm/ClassVisitor;)V", null, null);
        m.visitCode(); m.visitVarInsn(ALOAD, 0); m.visitVarInsn(ILOAD, 1); m.visitVarInsn(ALOAD, 2);
        m.visitMethodInsn(INVOKESPECIAL, "org/objectweb/asm/ClassVisitor", "<init>", "(ILorg/objectweb/asm/ClassVisitor;)V", false);
        m.visitInsn(RETURN); m.visitMaxs(3, 3); m.visitEnd(); w.visitEnd();
        return w.toByteArray();
    }

    @Test void raisesTheLevelAnAnonymousVisitorIsGiven() throws Exception {
        byte[] record = new ClassReader(Example.class.getName()).b;
        byte[] upgraded = LegacyAsmVisitorApi.upgrade(anonymousVisitor());
        assertSame(upgraded, LegacyAsmVisitorApi.upgrade(upgraded));
        class FixtureLoader extends ClassLoader {
            FixtureLoader() { super(LegacyAsmVisitorApiTest.class.getClassLoader()); }
            Class<?> define(byte[] b) { return defineClass("fixture.OldVisitor", b, 0, b.length); }
        }
        var ctor = new FixtureLoader().define(upgraded).getDeclaredConstructor(int.class, ClassVisitor.class);
        ctor.setAccessible(true);
        ClassVisitor visitor = (ClassVisitor) ctor.newInstance(ASM5, new ClassWriter(0));
        assertDoesNotThrow(() -> new ClassReader(record).accept(visitor, 0));
    }

    /**
     * An ASM4 method visitor that overrides only the 4-argument visitMethodInsn and inserts a call after the one it passes on (Player API's
     * constructor visitor): raised to ASM9 it must still see every call, and an interface call the old API cannot express goes on unchanged.
     */
    private static byte[] oldMethodVisitor(int version) {
        ClassWriter w = new ClassWriter(0);
        w.visit(version, ACC_PUBLIC, "fixture/OldMethodVisitor", null, "org/objectweb/asm/MethodVisitor", null);
        MethodVisitor m = w.visitMethod(ACC_PUBLIC, "<init>", "(Lorg/objectweb/asm/MethodVisitor;)V", null, null);
        m.visitCode(); m.visitVarInsn(ALOAD, 0); m.visitLdcInsn(ASM4); m.visitVarInsn(ALOAD, 1);
        m.visitMethodInsn(INVOKESPECIAL, "org/objectweb/asm/MethodVisitor", "<init>", "(ILorg/objectweb/asm/MethodVisitor;)V", false);
        m.visitInsn(RETURN); m.visitMaxs(3, 2); m.visitEnd();
        String old = "(ILjava/lang/String;Ljava/lang/String;Ljava/lang/String;)V";
        m = w.visitMethod(ACC_PUBLIC, "visitMethodInsn", old, null, null);
        m.visitCode();
        m.visitVarInsn(ALOAD, 0); m.visitVarInsn(ILOAD, 1); m.visitVarInsn(ALOAD, 2); m.visitVarInsn(ALOAD, 3); m.visitVarInsn(ALOAD, 4);
        m.visitMethodInsn(INVOKESPECIAL, "org/objectweb/asm/MethodVisitor", "visitMethodInsn", old, false);
        m.visitVarInsn(ALOAD, 0); m.visitIntInsn(SIPUSH, INVOKESTATIC); m.visitLdcInsn("x/Hook"); m.visitLdcInsn("after"); m.visitLdcInsn("()V");
        m.visitMethodInsn(INVOKESPECIAL, "org/objectweb/asm/MethodVisitor", "visitMethodInsn", old, false);
        m.visitInsn(RETURN); m.visitMaxs(5, 5); m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @Test void anOldMethodVisitorStillSeesMethodCallsWhenRaised() throws Exception {
        for (int version : new int[] {V1_6, V1_8}) {
            byte[] upgraded = LegacyAsmVisitorApi.upgrade(oldMethodVisitor(version));
            assertSame(upgraded, LegacyAsmVisitorApi.upgrade(upgraded));
            class FixtureLoader extends ClassLoader {
                FixtureLoader() { super(LegacyAsmVisitorApiTest.class.getClassLoader()); }
                Class<?> define(byte[] b) { return defineClass("fixture.OldMethodVisitor", b, 0, b.length); }
            }
            org.objectweb.asm.tree.MethodNode out = new org.objectweb.asm.tree.MethodNode(ASM9);
            MethodVisitor visitor = (MethodVisitor) new FixtureLoader().define(upgraded).getConstructor(MethodVisitor.class).newInstance(out);
            visitor.visitMethodInsn(INVOKESPECIAL, "a/Super", "<init>", "()V", false);
            visitor.visitMethodInsn(INVOKESTATIC, "a/Iface", "of", "()V", true);
            var calls = new java.util.ArrayList<String>();
            for (var n : out.instructions) if (n instanceof org.objectweb.asm.tree.MethodInsnNode c) calls.add(c.owner + "." + c.name + " " + c.itf);
            assertEquals(java.util.List.of("a/Super.<init> false", "x/Hook.after false", "a/Iface.of true"), calls, "version " + version);
        }
    }
}
