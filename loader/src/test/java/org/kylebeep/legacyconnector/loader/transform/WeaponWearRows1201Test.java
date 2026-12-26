package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.objectweb.asm.Opcodes.ACC_PUBLIC;
import static org.objectweb.asm.Opcodes.ALOAD;
import static org.objectweb.asm.Opcodes.INVOKESPECIAL;
import static org.objectweb.asm.Opcodes.INVOKEVIRTUAL;
import static org.objectweb.asm.Opcodes.IRETURN;
import static org.objectweb.asm.Opcodes.V17;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Calls of {@code hurtEnemy} by legacy mods reach the helper that wears the weapon as up to 1.20.1; a mod's own class above keeps its override. */
class WeaponWearRows1201Test {
    private static final String HIT = "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;)Z";
    private static final String HELPER = "org/kylebeep/legacyconnector/v1_20_1/migrate/WeaponWear1201";

    /** An item class whose {@code hurtEnemy} makes the call. */
    private static ClassNode item(String name, String parent, int opcode, String owner) {
        ClassNode node = new ClassNode();
        node.version = V17;
        node.access = ACC_PUBLIC;
        node.name = name;
        node.superName = parent;
        MethodNode m = new MethodNode(ACC_PUBLIC, "hurtEnemy", HIT, null, null);
        for (int i = 0; i < 4; i++) m.instructions.add(new VarInsnNode(ALOAD, i));
        m.instructions.add(new MethodInsnNode(opcode, owner, "hurtEnemy", HIT, false));
        m.instructions.add(new InsnNode(IRETURN));
        m.maxStack = 4;
        m.maxLocals = 4;
        node.methods.add(m);
        return node;
    }

    private static String called(ClassNode node, ClassNode... all) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        for (ClassNode n : all) h.add(n);
        Mc1201Migration.apply(node, h);
        for (AbstractInsnNode in : node.methods.get(0).instructions) {
            // before a super call stands the guard against a helper that comes back to the override (SuperCalls)
            if (in instanceof MethodInsnNode c && c.name.endsWith("urtEnemy")) return c.owner + "." + c.name;
        }
        return "";
    }

    @Test
    void theSuperCallWearsAtOnce() {
        ClassNode axe = item("test/Axe", "net/minecraft/world/item/AxeItem", INVOKESPECIAL, "net/minecraft/world/item/AxeItem");
        assertEquals(HELPER + ".superHurtEnemy", called(axe, axe));
    }

    @Test
    void aModsParentKeepsItsOverride() {
        ClassNode blade = item("test/Blade", "net/minecraft/world/item/SwordItem", INVOKESPECIAL, "net/minecraft/world/item/SwordItem");
        ClassNode longBlade = item("test/LongBlade", "test/Blade", INVOKESPECIAL, "test/Blade");
        assertEquals("test/Blade.hurtEnemy", called(longBlade, blade, longBlade));
    }

    @Test
    void aCallOnAnyItemWears() {
        ClassNode wrapper = item("test/Wrapper", "net/minecraft/world/item/Item", INVOKEVIRTUAL, "net/minecraft/world/item/Item");
        assertEquals(HELPER + ".hurtEnemy", called(wrapper, wrapper));
    }
}
