package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.*;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Overrides and calls of the old size, eye height and seat methods reach {@code OldBody1201}. */
class OldBodyRows1201Test {
    private static final String MIGRATE = "org/kylebeep/legacyconnector/v1_20_1/migrate/", ZOMBIE = "net/minecraft/world/entity/monster/Zombie";
    private static final String DIMENSIONS = "Lnet/minecraft/world/entity/EntityDimensions;", POSE = "Lnet/minecraft/world/entity/Pose;";
    private static final String EYES = "(" + POSE + DIMENSIONS + ")F", SIZE = "(" + POSE + ")" + DIMENSIONS;

    private static ClassNode mob(String parent) {
        ClassNode node = new ClassNode();
        node.version = V17;
        node.access = ACC_PUBLIC;
        node.name = "test/Mob";
        node.superName = parent;
        return node;
    }

    /** An override that hands on to the parent's method. */
    private static MethodNode handsOn(ClassNode node, int access, String name, String desc) {
        MethodNode m = new MethodNode(access, name, desc, null, null);
        int slot = 0;
        m.instructions.add(new VarInsnNode(ALOAD, slot++));
        for (Type t : Type.getArgumentTypes(desc)) m.instructions.add(new VarInsnNode(t.getOpcode(ILOAD), slot++));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, node.superName, name, desc, false));
        m.instructions.add(new InsnNode(Type.getReturnType(desc).getOpcode(IRETURN)));
        m.maxStack = m.maxLocals = slot;
        node.methods.add(m);
        return m;
    }

    private static void apply(ClassNode node) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h);
    }

    private static MethodNode declared(ClassNode node, String name, String desc) {
        return node.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(desc)).findFirst().orElse(null);
    }

    private static MethodInsnNode call(MethodNode m, String owner, String name) {
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof MethodInsnNode c && c.owner.equals(owner) && c.name.equals(name)) return c;
        }
        return null;
    }

    @Test
    void aSizeFactorIsTheAgesAndNotTheAttributes() {
        ClassNode node = mob(ZOMBIE);
        MethodNode scale = handsOn(node, ACC_PUBLIC, "getScale", "()F");
        apply(node);
        assertEquals("getAgeScale", scale.name);
        assertNotNull(call(scale, ZOMBIE, "getAgeScale"));
        assertNull(declared(node, "getScale", "()F"));
    }

    @Test
    void ownEyesStayBesideAnOwnSize() {
        ClassNode node = mob(ZOMBIE);
        MethodNode size = handsOn(node, ACC_PUBLIC, "getDimensions", SIZE), eyes = handsOn(node, ACC_PROTECTED, "getStandingEyeHeight", EYES);
        apply(node);
        assertEquals("getDefaultDimensions", size.name);
        assertTrue(node.interfaces.contains(MIGRATE + "LegacyStandingEyeSource"));
        assertTrue((declared(node, "getStandingEyeHeight", EYES).access & ACC_PUBLIC) != 0, "an interface's method is public");
        assertNotNull(call(eyes, MIGRATE + "OldBody1201", "superStandingEyeHeight"));
    }

    @Test
    void ownEyesAloneLeaveTheSizeToTheGame() {
        ClassNode node = mob(ZOMBIE);
        handsOn(node, ACC_PROTECTED, "getStandingEyeHeight", EYES);
        apply(node);
        assertNull(declared(node, "getDefaultDimensions", SIZE)); // it answered the type's size, a baby's too
    }

    @Test
    void aProjectilesEyesAreAskedToo() {
        ClassNode node = mob("net/minecraft/world/entity/projectile/AbstractArrow");
        MethodNode eyes = handsOn(node, ACC_PROTECTED, "getEyeHeight", EYES);
        apply(node);
        assertTrue(node.interfaces.contains(MIGRATE + "LegacyEyeHeightSource"));
        assertNotNull(call(eyes, MIGRATE + "OldBody1201", "superEyeHeight"));
    }

    @Test
    void aBoatsOwnSeatLeavesThePlacesToTheGame() {
        ClassNode node = mob("net/minecraft/world/entity/vehicle/Boat");
        MethodNode seat = handsOn(node, ACC_PUBLIC, "getPassengersRidingOffset", "()D");
        apply(node);
        assertTrue(node.interfaces.contains(MIGRATE + "LegacyPassengerOffsetSource"));
        assertTrue(node.methods.stream().noneMatch(m -> m.name.equals("getPassengerAttachmentPoint")));
        assertNotNull(call(seat, MIGRATE + "OldBody1201", "superPassengersRidingOffset"));
    }
}
