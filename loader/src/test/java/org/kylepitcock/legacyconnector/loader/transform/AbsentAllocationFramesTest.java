package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.*;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.ClassNode;

class AbsentAllocationFramesTest {
    /** Java 5 class files have no stack-map frames: the stubbed call's dead tail ends at the next switch target, not at the method's end. */
    @Test void framelessSwitchKeepsTheCasesAfterAStubbedCall() throws Exception {
        ClassWriter original = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        original.visit(Opcodes.V1_5, Opcodes.ACC_PUBLIC, "example/Frameless", null, "java/lang/Object", null);
        var m = original.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", "(I)I", null, null);
        Label binder = new Label(), fallback = new Label(), other = new Label();
        m.visitCode();
        m.visitVarInsn(Opcodes.ILOAD, 0);
        m.visitTableSwitchInsn(1, 2, other, binder, fallback);
        m.visitLabel(binder);
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "missing/Binder", "get", "()I", false);
        m.visitInsn(Opcodes.IRETURN);
        m.visitLabel(fallback);
        m.visitInsn(Opcodes.ICONST_2);
        m.visitInsn(Opcodes.IRETURN);
        m.visitLabel(other);
        m.visitInsn(Opcodes.ICONST_0);
        m.visitInsn(Opcodes.IRETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        original.visitEnd();
        ClassNode node = new ClassNode();
        new ClassReader(original.toByteArray()).accept(node, 0);
        assertEquals(1, AbsentDependencyStubber.apply(node, new Hierarchy(ShimIndex.empty(), getClass().getClassLoader())));
        var result = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(result);
        byte[] bytes = result.toByteArray();
        Class<?> cls = new ClassLoader() {
            Class<?> load() { return defineClass("example.Frameless", bytes, 0, bytes.length); }
        }.load();
        var run = cls.getMethod("run", int.class);
        assertEquals(2, run.invoke(null, 2));
        assertEquals(0, run.invoke(null, 7));
        var e = assertThrows(InvocationTargetException.class, () -> run.invoke(null, 1));
        assertInstanceOf(NoClassDefFoundError.class, e.getCause());
    }

    @Test void skippedOptionalConstructorStillVerifiesAcrossArgumentBranches() throws Exception {
        ClassWriter original = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        original.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "example/OptionalPath", null, "java/lang/Object", null);
        var m = original.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", "(Z)V", null, null);
        Label end = new Label(), second = new Label(), ready = new Label();
        m.visitCode();
        m.visitVarInsn(Opcodes.ILOAD, 0);
        m.visitJumpInsn(Opcodes.IFEQ, end);
        // The absent field causes the first throw. The allocation is then removed from its dead tail.
        m.visitFieldInsn(Opcodes.GETSTATIC, "missing/Library", "config", "I");
        m.visitInsn(Opcodes.POP);
        m.visitTypeInsn(Opcodes.NEW, "missing/Optional");
        m.visitInsn(Opcodes.DUP);
        m.visitVarInsn(Opcodes.ILOAD, 0);
        m.visitJumpInsn(Opcodes.IFEQ, second);
        m.visitInsn(Opcodes.ICONST_1);
        m.visitJumpInsn(Opcodes.GOTO, ready);
        m.visitLabel(second);
        m.visitInsn(Opcodes.ICONST_0);
        m.visitLabel(ready);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, "missing/Optional", "<init>", "(I)V", false);
        m.visitInsn(Opcodes.POP);
        m.visitLabel(end);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        original.visitEnd();
        ClassNode node = new ClassNode();
        new ClassReader(original.toByteArray()).accept(node, 0);
        var h = new Hierarchy(ShimIndex.empty(), getClass().getClassLoader());
        assertEquals(1, AbsentDependencyStubber.apply(node, h));
        var result = new ClassWriter(0);
        node.accept(result);
        byte[] bytes = result.toByteArray();
        Class<?> cls = new ClassLoader() {
            Class<?> load() { return defineClass("example.OptionalPath", bytes, 0, bytes.length); }
        }.load();
        var run = cls.getMethod("run", boolean.class);
        run.invoke(null, false);
        var e = assertThrows(InvocationTargetException.class, () -> run.invoke(null, true));
        assertInstanceOf(NoClassDefFoundError.class, e.getCause());
    }
    @Test void preservesLiveSourceLinesAfterStubbingAnOptionalBranch() throws Exception {
        ClassWriter original = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        original.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "example/LinePath", null, "java/lang/Object", null);
        original.visitSource("LinePath.java", null);
        var m = original.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", "(Z)V", null, null);
        Label optional = new Label(), live = new Label(), end = new Label();
        m.visitCode();
        m.visitVarInsn(Opcodes.ILOAD, 0);
        m.visitJumpInsn(Opcodes.IFEQ, live);
        m.visitLabel(optional);
        m.visitLineNumber(10, optional);
        m.visitFieldInsn(Opcodes.GETSTATIC, "missing/Library", "config", "I");
        m.visitInsn(Opcodes.POP);
        m.visitLabel(live);
        m.visitLineNumber(20, live);
        m.visitInsn(Opcodes.ACONST_NULL);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Object", "toString", "()Ljava/lang/String;", false);
        m.visitInsn(Opcodes.POP);
        m.visitInsn(Opcodes.RETURN);
        m.visitLabel(end);
        m.visitLineNumber(30, end);
        m.visitMaxs(0, 0);
        m.visitEnd();
        original.visitEnd();
        ClassNode node = new ClassNode();
        new ClassReader(original.toByteArray()).accept(node, 0);
        var hierarchy = new Hierarchy(ShimIndex.empty(), getClass().getClassLoader());
        assertEquals(1, AbsentDependencyStubber.apply(node, hierarchy));
        var writer = new ClassWriter(0);
        node.accept(writer);
        byte[] bytes = writer.toByteArray();
        Class<?> cls = new ClassLoader() {
            Class<?> load() { return defineClass("example.LinePath", bytes, 0, bytes.length); }
        }.load();
        var error = assertThrows(InvocationTargetException.class, () -> cls.getMethod("run", boolean.class).invoke(null, false));
        assertInstanceOf(NullPointerException.class, error.getCause());
        assertEquals(20, error.getCause().getStackTrace()[0].getLineNumber());
    }

    @Test void removesDisconnectedBranchTailsThatStillInvokeConstructors() throws Exception {
        ClassWriter original = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        original.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "example/DeadConstructor", null, "java/lang/Object", null);
        var m = original.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", "(Z)V", null, null);
        Label end = new Label(), alternative = new Label(), join = new Label();
        m.visitCode();
        m.visitVarInsn(Opcodes.ILOAD, 0);
        m.visitJumpInsn(Opcodes.IFEQ, end);
        m.visitFieldInsn(Opcodes.GETSTATIC, "missing/Library", "config", "I");
        m.visitInsn(Opcodes.POP);
        m.visitTypeInsn(Opcodes.NEW, "java/lang/StringBuilder");
        m.visitInsn(Opcodes.DUP);
        m.visitVarInsn(Opcodes.ILOAD, 0);
        m.visitJumpInsn(Opcodes.IFEQ, alternative);
        m.visitInsn(Opcodes.ICONST_1);
        m.visitJumpInsn(Opcodes.GOTO, join);
        m.visitLabel(alternative);
        m.visitInsn(Opcodes.ICONST_2);
        m.visitLabel(join);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/StringBuilder", "<init>", "(I)V", false);
        m.visitInsn(Opcodes.POP);
        m.visitLabel(end);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        original.visitEnd();
        ClassNode node = new ClassNode();
        new ClassReader(original.toByteArray()).accept(node, 0);
        var hierarchy = new Hierarchy(ShimIndex.empty(), getClass().getClassLoader());
        assertEquals(1, AbsentDependencyStubber.apply(node, hierarchy));
        var writer = new ClassWriter(0);
        node.accept(writer);
        byte[] bytes = writer.toByteArray();
        Class<?> cls = new ClassLoader() {
            Class<?> load() { return defineClass("example.DeadConstructor", bytes, 0, bytes.length); }
        }.load();
        var run = cls.getMethod("run", boolean.class);
        run.invoke(null, false);
        var failure = assertThrows(InvocationTargetException.class, () -> run.invoke(null, true));
        assertInstanceOf(NoClassDefFoundError.class, failure.getCause());
    }

    @Test void pruningExpandsCompressedFramesBeforeDiscardingAnAppend() throws Exception {
        ClassWriter original = new ClassWriter(0);
        original.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "example/Compressed", null, "java/lang/Object", null);
        var m = original.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", "(Z)I", null, null);
        Label end = new Label(), removed = new Label();
        m.visitCode();
        m.visitVarInsn(Opcodes.ILOAD, 0);
        m.visitJumpInsn(Opcodes.IFEQ, end);
        m.visitFieldInsn(Opcodes.GETSTATIC, "missing/Library", "config", "I");
        m.visitInsn(Opcodes.POP);
        m.visitInsn(Opcodes.ICONST_1);
        m.visitVarInsn(Opcodes.ISTORE, 1);
        m.visitJumpInsn(Opcodes.GOTO, removed);
        m.visitLabel(removed);
        m.visitFrame(Opcodes.F_APPEND, 1, new Object[]{Opcodes.INTEGER}, 0, null);
        m.visitVarInsn(Opcodes.ILOAD, 1);
        m.visitInsn(Opcodes.POP);
        m.visitLabel(end);
        m.visitFrame(Opcodes.F_CHOP, 1, null, 0, null);
        m.visitVarInsn(Opcodes.ILOAD, 0);
        m.visitInsn(Opcodes.IRETURN);
        m.visitMaxs(1, 2);
        m.visitEnd();
        original.visitEnd();
        ClassNode node = new ClassNode();
        new ClassReader(original.toByteArray()).accept(node, 0);
        var hierarchy = new Hierarchy(ShimIndex.empty(), getClass().getClassLoader());
        assertEquals(1, AbsentDependencyStubber.apply(node, hierarchy));
        var writer = new ClassWriter(0);
        node.accept(writer);
        byte[] bytes = writer.toByteArray();
        Class<?> cls = new ClassLoader() {
            Class<?> load() { return defineClass("example.Compressed", bytes, 0, bytes.length); }
        }.load();
        var run = cls.getMethod("run", boolean.class);
        assertEquals(0, run.invoke(null, false));
        var failure = assertThrows(InvocationTargetException.class, () -> run.invoke(null, true));
        assertInstanceOf(NoClassDefFoundError.class, failure.getCause());
    }

}
