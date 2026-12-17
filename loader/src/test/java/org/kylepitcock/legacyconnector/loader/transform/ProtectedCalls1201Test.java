package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

class ProtectedCalls1201Test {
    private static final String BLOCK = "net/minecraft/world/level/block/Block";
    private static final String ON_REMOVE_DESC =
            "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Z)V";

    private static ClassNode caller(String name, String superName, String receiver) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.name = name;
        n.superName = superName;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "poke", "(L" + receiver + ";)V", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        m.instructions.add(new InsnNode(Opcodes.ICONST_0));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, receiver, "onRemove", ON_REMOVE_DESC, false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        n.methods.add(m);
        return n;
    }

    private static List<String> calls(ClassNode n) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode in : n.methods.get(0).instructions) if (in instanceof MethodInsnNode mi) out.add(mi.owner + "." + mi.name);
        return out;
    }

    @Test
    void protectedCallOnAnotherBlockGoesThroughTheHelper() {
        ClassNode n = caller("mod/Gong", BLOCK, BLOCK);
        assertEquals(1, ProtectedCalls1201.apply(n, new Mc1201Hierarchy().add(n)));
        // the boolean argument is boxed into the argument array
        assertEquals(List.of("java/lang/Boolean.valueOf", "org/kylepitcock/legacyconnector/v1_20_1/migrate/ProtectedAccess1201.invoke"), calls(n));
    }

    @Test
    void protectedCallOnTheOwnClassStaysLegal() {
        ClassNode n = caller("mod/Gong", BLOCK, "mod/Gong");
        assertEquals(0, ProtectedCalls1201.apply(n, new Mc1201Hierarchy().add(n)));
        assertEquals(List.of("mod/Gong.onRemove"), calls(n));
    }

    @Test
    void publicMethodsAreLeftAlone() {
        ClassNode n = caller("mod/Other", "java/lang/Object", BLOCK);
        MethodInsnNode call = (MethodInsnNode) n.methods.get(0).instructions.getLast().getPrevious();
        call.name = "defaultBlockState";
        call.desc = "()Lnet/minecraft/world/level/block/state/BlockState;";
        assertEquals(0, ProtectedCalls1201.apply(n, new Mc1201Hierarchy().add(n)));
    }

    private static final String LEGACY_SINGLE = "net/minecraft/world/level/levelgen/structure/pools/LegacySinglePoolElement";
    private static final String LEGACY_SINGLE_CTOR = "(Lcom/mojang/datafixers/util/Either;Lnet/minecraft/core/Holder;"
            + "Lnet/minecraft/world/level/levelgen/structure/pools/StructureTemplatePool$Projection;Ljava/util/Optional;)V";

    /** {@code static LegacySinglePoolElement make() { return new LegacySinglePoolElement(null, null, null, null); }} in {@code name} */
    private static ClassNode maker(String name, String superName) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.name = name;
        n.superName = superName;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "make", "()L" + LEGACY_SINGLE + ";", null, null);
        m.instructions.add(new TypeInsnNode(Opcodes.NEW, LEGACY_SINGLE));
        m.instructions.add(new InsnNode(Opcodes.DUP));
        for (int i = 0; i < 4; i++) m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, LEGACY_SINGLE, "<init>", LEGACY_SINGLE_CTOR, false));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = 6;
        m.maxLocals = 0;
        n.methods.add(m);
        return n;
    }

    /**
     * 1.21.1 made the pool elements' constructors protected (and gave them a liquid-settings parameter); a 1.19.2 mod built one through a constructor
     * invoker, which the loader turns into a plain {@code new}: from a mod class that is an IllegalAccessError, so it is built through the helper.
     */
    @Test
    void newOfAProtectedConstructorGoesThroughTheHelper() throws Exception {
        assertTrue(ProtectedCalls1201.isProtectedConstructor(LEGACY_SINGLE, LEGACY_SINGLE_CTOR), "the table lists the constructor");
        ClassNode n = maker("mod/Villages", "java/lang/Object");
        assertEquals(1, ProtectedCalls1201.apply(n, new Mc1201Hierarchy().add(n)));
        assertEquals(List.of("org/kylepitcock/legacyconnector/v1_20_1/migrate/ProtectedAccess1201.construct"), calls(n));
        for (AbstractInsnNode in : n.methods.get(0).instructions) {
            assertTrue(in.getOpcode() != Opcodes.NEW || !((TypeInsnNode) in).desc.equals(LEGACY_SINGLE), "no NEW of the element is left");
        }
        new org.objectweb.asm.tree.analysis.Analyzer<>(new org.objectweb.asm.tree.analysis.BasicVerifier()).analyze(n.name, n.methods.get(0));
        org.objectweb.asm.ClassWriter w = new org.objectweb.asm.ClassWriter(0);
        n.accept(w);
        assertTrue(w.toByteArray().length > 0);
    }

    @Test
    void superCallOfAProtectedConstructorStaysLegal() {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.name = "mod/MyElement";
        n.superName = LEGACY_SINGLE;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (int i = 0; i < 4; i++) m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, LEGACY_SINGLE, "<init>", LEGACY_SINGLE_CTOR, false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        n.methods.add(m);
        assertEquals(0, ProtectedCalls1201.apply(n, new Mc1201Hierarchy().add(n)));
        assertEquals(List.of(LEGACY_SINGLE + ".<init>"), calls(n));
    }

    @Test
    void newOfAPublicConstructorIsLeftAlone() {
        ClassNode n = maker("mod/Villages", "java/lang/Object");
        MethodNode m = n.methods.get(0);
        // the same shape, but a constructor the table does not list as protected
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode mi) mi.desc = "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V";
        assertEquals(0, ProtectedCalls1201.apply(n, new Mc1201Hierarchy().add(n)));
        assertEquals(List.of(LEGACY_SINGLE + ".<init>"), calls(n));
    }
}
