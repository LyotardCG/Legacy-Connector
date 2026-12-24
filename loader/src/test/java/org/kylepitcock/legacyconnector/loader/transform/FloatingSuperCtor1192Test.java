package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A 1.19.2 class extending Vec3i (or BlockPos) whose constructor calls {@code super(double, double, double)}, a constructor 1.19.3 removed: the super call
 * stays a constructor call, now {@code (III)V}, each coordinate floored by a helper (a track node location crashed the server, pack client run 41).
 * A plain {@code new Vec3i(double, ...)} still goes to the factory.
 */
class FloatingSuperCtor1192Test implements Opcodes {
    private static final String FLOOR = "org/kylepitcock/legacyconnector/v1_19_2/migrate/Stage1Level";

    private static ClassNode subclass(String superName) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/Location";
        n.superName = superName;
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", "(DDD)V", null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new VarInsnNode(DLOAD, 1));
        init.instructions.add(new VarInsnNode(DLOAD, 3));
        init.instructions.add(new VarInsnNode(DLOAD, 5));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, superName, "<init>", "(DDD)V", false));
        init.instructions.add(new InsnNode(RETURN));
        init.maxStack = 7;
        init.maxLocals = 7;
        n.methods.add(init);
        return n;
    }

    private static List<MethodInsnNode> calls(ClassNode n) {
        List<MethodInsnNode> out = new ArrayList<>();
        for (MethodNode m : n.methods) for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c) out.add(c);
        return out;
    }

    private static void check(String superName) {
        ClassNode n = subclass(superName);
        Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource("1.19.2"));
        List<MethodInsnNode> calls = calls(n);
        MethodInsnNode sup = calls.stream().filter(c -> c.name.equals("<init>")).findFirst().orElse(null);
        assertNotNull(sup, "the super call stays a constructor call");
        assertEquals(INVOKESPECIAL, sup.getOpcode());
        assertEquals(superName, sup.owner);
        assertEquals("(III)V", sup.desc);
        assertEquals(3, calls.stream().filter(c -> c.owner.equals(FLOOR) && c.name.equals("floor") && c.desc.equals("(D)I")).count());
    }

    @Test
    void aVec3iSubclassFloorsItsCoordinates() {
        check("net/minecraft/core/Vec3i");
    }

    @Test
    void aBlockPosSubclassFloorsItsCoordinates() {
        check("net/minecraft/core/BlockPos");
    }

    @Test
    void aPlainNewStillUsesTheFactory() {
        Mc1201Tables.Call c = Mc1201Tables.forSource("1.19.2").calls.get("net/minecraft/core/Vec3i.<init>(DDD)V");
        assertNotNull(c);
        assertEquals("newVec3i", c.helperName());
    }
}
