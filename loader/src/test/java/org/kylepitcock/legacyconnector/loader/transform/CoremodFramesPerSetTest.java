package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Frames a coremod's patch gets recomputed with merge the classes of the coremod set the class belongs to. A pack with coremods of two
 * Minecraft versions loaded the second set's launch loader over the first's: a 1.7.10 mod's own classes were then unknown, the lenient
 * pass merged them to Object, and the class failed to verify (DragonAPI's DirectResourceManager: a ternary of two resource classes).
 */
class CoremodFramesPerSetTest {
    /** A launch class loader stand-in: serves the given class files as resources. */
    private static final class Classes extends ClassLoader {
        private final Map<String, byte[]> files = new HashMap<>();

        Classes() {
            super(null);
        }

        Classes add(byte[] bytes) {
            files.put(new ClassReader(bytes).getClassName() + ".class", bytes);
            return this;
        }

        @Override
        public InputStream getResourceAsStream(String name) {
            byte[] b = files.get(name);
            return b == null ? null : new ByteArrayInputStream(b);
        }
    }

    private static byte[] type(String name, String superName) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, name, null, superName, null);
        if (name.equals("mod/Base")) w.visitField(Opcodes.ACC_PUBLIC, "f", "I", null, null).visitEnd();
        MethodVisitor init = w.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, superName, "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(1, 1);
        init.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static Classes mods() {
        return new Classes().add(type("mod/Base", "java/lang/Object")).add(type("mod/SubA", "mod/Base")).add(type("mod/SubB", "mod/Base"))
                .add(type("mod/ExBase", "java/lang/Exception")).add(type("mod/ExA", "mod/ExBase")).add(type("mod/ExB", "mod/ExBase"));
    }

    /** {@code (b ? new SubA() : new SubB()).f}, and one handler for ExA and ExB that reads the ExBase it caught. */
    private static byte[] holder(int flags) {
        ClassWriter w = new ClassWriter(flags) {
            @Override
            protected String getCommonSuperClass(String a, String b) {
                return a.startsWith("mod/Ex") ? "mod/ExBase" : "mod/Base"; // the coremod's own writer under LaunchWrapper saw every class
            }
        };
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "mod/Holder", null, "java/lang/Object", null);
        MethodVisitor pick = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "pick", "(Z)I", null, null);
        pick.visitCode();
        Label other = new Label(), join = new Label();
        pick.visitVarInsn(Opcodes.ILOAD, 0);
        pick.visitJumpInsn(Opcodes.IFEQ, other);
        pick.visitTypeInsn(Opcodes.NEW, "mod/SubA");
        pick.visitInsn(Opcodes.DUP);
        pick.visitMethodInsn(Opcodes.INVOKESPECIAL, "mod/SubA", "<init>", "()V", false);
        pick.visitJumpInsn(Opcodes.GOTO, join);
        pick.visitLabel(other);
        pick.visitTypeInsn(Opcodes.NEW, "mod/SubB");
        pick.visitInsn(Opcodes.DUP);
        pick.visitMethodInsn(Opcodes.INVOKESPECIAL, "mod/SubB", "<init>", "()V", false);
        pick.visitLabel(join);
        pick.visitFieldInsn(Opcodes.GETFIELD, "mod/Base", "f", "I");
        pick.visitInsn(Opcodes.IRETURN);
        pick.visitMaxs(0, 0);
        pick.visitEnd();

        MethodVisitor handle = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "handle", "()I", null, null);
        handle.visitCode();
        Label start = new Label(), end = new Label(), handler = new Label();
        handle.visitTryCatchBlock(start, end, handler, "mod/ExA");
        handle.visitTryCatchBlock(start, end, handler, "mod/ExB");
        handle.visitLabel(start);
        handle.visitMethodInsn(Opcodes.INVOKESTATIC, "mod/Holder", "risky", "()V", false);
        handle.visitLabel(end);
        handle.visitInsn(Opcodes.ICONST_0);
        handle.visitInsn(Opcodes.IRETURN);
        handle.visitLabel(handler);
        handle.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "mod/ExBase", "code", "()I", false);
        handle.visitInsn(Opcodes.IRETURN);
        handle.visitMaxs(0, 0);
        handle.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    /** The stack types of every frame in the class's methods. */
    private static List<Object> frameStacks(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.EXPAND_FRAMES);
        List<Object> stacks = new ArrayList<>();
        for (MethodNode m : node.methods) {
            for (AbstractInsnNode insn : m.instructions) if (insn instanceof FrameNode f && f.stack != null) stacks.addAll(f.stack);
        }
        return stacks;
    }

    @Test
    void framesMergeTheOwnSetsClassesAfterAnotherSetLoaded() {
        CompatClassWriter.Frames sevenTen = CompatClassWriter.framesLoader(mods(), LegacyVersion.V1_7_10);
        CompatClassWriter.framesLoader(new Classes(), LegacyVersion.V1_12_2); // the 1.12.2 coremods load next and see none of these jars
        byte[] out = CompatClassWriter.within(sevenTen, () -> LegacyCoreModTransformers.recomputeMaxs(holder(ClassWriter.COMPUTE_MAXS)));
        List<Object> stacks = frameStacks(out);
        assertTrue(stacks.contains("mod/Base"), "ternary of SubA and SubB merges to their superclass: " + stacks);
        assertTrue(stacks.contains("mod/ExBase"), "handler of ExA and ExB catches their superclass: " + stacks);
        assertTrue(!stacks.contains("java/lang/Object"), "nothing merged to Object: " + stacks);
    }

    @Test
    void anotherSetsCoremodsMergeTheOwnersClassesFirst() {
        CompatClassWriter.Frames owner = CompatClassWriter.framesLoader(mods(), LegacyVersion.V1_7_10);
        CompatClassWriter.Frames foreign = CompatClassWriter.framesLoader(new Classes(), LegacyVersion.V1_12_2);
        byte[] out = CompatClassWriter.within(owner.with(foreign), () -> LegacyCoreModTransformers.recomputeMaxs(holder(ClassWriter.COMPUTE_MAXS)));
        assertTrue(frameStacks(out).contains("mod/Base"), frameStacks(out).toString());
    }

    @Test
    void unknownTypesKeepTheCoremodsOwnFramesWhereObjectWouldNotVerify() {
        // classes this set cannot see: the lenient merge to Object would fail at the field read and the handler's call, so the coremod's
        // own frames (its writer saw every class) are kept
        CompatClassWriter.Frames blind = CompatClassWriter.framesLoader(new Classes(), LegacyVersion.V1_12_2);
        byte[] coremods = holder(ClassWriter.COMPUTE_FRAMES);
        byte[] out = CompatClassWriter.within(blind, () -> LegacyCoreModTransformers.recomputeMaxs(coremods));
        List<Object> stacks = frameStacks(out);
        assertTrue(stacks.contains("mod/Base") && stacks.contains("mod/ExBase"), "coremod's frames kept: " + stacks);
    }
}
