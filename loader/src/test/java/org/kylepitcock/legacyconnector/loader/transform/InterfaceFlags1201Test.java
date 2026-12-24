package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** {@link InterfaceFlags} in the 1.20.1 pipeline: only exact class kinds ({@link Mc1201Hierarchy#exactInterface}) correct a call. */
class InterfaceFlags1201Test {
    private static final String ENVIRONMENT = "com/mojang/authlib/Environment";

    /** A mod class calling authlib 4's interface {@code Environment.sessionHost()} and a Minecraft interface method, both as invokeinterface. */
    private static ClassNode modClass() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "m/Fetch", null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", "(L" + ENVIRONMENT + ";Lnet/minecraft/core/Holder;)V", null, null);
        mv.visitCode();
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, ENVIRONMENT, "sessionHost", "()Ljava/lang/String;", true);
        mv.visitInsn(Opcodes.POP);
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "net/minecraft/core/Holder", "value", "()Ljava/lang/Object;", true);
        mv.visitInsn(Opcodes.POP);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        ClassNode node = new ClassNode();
        new ClassReader(cw.toByteArray()).accept(node, 0);
        return node;
    }

    @Test
    void aHostTypeThatBecameAClassIsCalledAsOne() {
        ClassNode node = modClass();
        Mc1201Hierarchy h = new Mc1201Hierarchy().add(node);
        assertEquals(1, InterfaceFlags.apply(node, h::exactInterface), "only Environment changes: Holder is called as the interface it is");
        MethodInsnNode env = null, holder = null;
        for (AbstractInsnNode i : node.methods.stream().filter(m -> m.name.equals("run")).findFirst().orElseThrow().instructions) {
            if (i instanceof MethodInsnNode c && c.owner.equals(ENVIRONMENT)) env = c;
            if (i instanceof MethodInsnNode c && c.owner.equals("net/minecraft/core/Holder")) holder = c;
        }
        assertEquals(Opcodes.INVOKEVIRTUAL, env.getOpcode());
        assertFalse(env.itf);
        assertEquals(Opcodes.INVOKEINTERFACE, holder.getOpcode());
        assertTrue(holder.itf);
    }

    @Test
    void onlyExactKindsAreAnswered() {
        ClassNode node = modClass();
        Mc1201Hierarchy h = new Mc1201Hierarchy().add(node);
        assertEquals(Boolean.FALSE, h.exactInterface(ENVIRONMENT));
        assertEquals(Boolean.TRUE, h.exactInterface("net/minecraft/core/Holder"), "the Minecraft tree records each class's kind");
        assertEquals(Boolean.FALSE, h.exactInterface("net/minecraft/world/level/block/Block"));
        assertEquals(Boolean.FALSE, h.exactInterface("m/Fetch"), "the jar's own class answers by its flags");
        assertNull(h.exactInterface("nowhere/Absent"));
    }

    /**
     * Forge 36's {@code BusBuilder} was a class with a static {@code builder()}; NeoForge's is an interface with that static method. The legacy call
     * ({@code invokestatic} without the interface flag, as Pixelmon 9 calls it) gets the flag from the host class's own kind; without it the JVM threw
     * IncompatibleClassChangeError ("must be InterfaceMethod") in the mod's constructor.
     */
    @Test
    void aStaticCallToAHostTypeThatIsAnInterfaceNowCarriesTheFlag() {
        String bus = "net/neoforged/bus/api/BusBuilder";
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "m/Main", null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "bus", "()L" + bus + ";", null, null);
        mv.visitCode();
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, bus, "builder", "()L" + bus + ";", false);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        ClassNode node = new ClassNode();
        new ClassReader(cw.toByteArray()).accept(node, 0);
        Mc1201Hierarchy h = new Mc1201Hierarchy().add(node);
        assertEquals(1, InterfaceFlags.apply(node, h::exactInterface));
        MethodInsnNode call = (MethodInsnNode) java.util.Arrays.stream(node.methods.get(0).instructions.toArray())
                .filter(x -> x instanceof MethodInsnNode).findFirst().orElseThrow();
        assertEquals(Opcodes.INVOKESTATIC, call.getOpcode());
        assertTrue(call.itf);
    }
}
