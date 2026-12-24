package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A 1.20.1 entity's {@code changeDimension(ServerLevel)} override (a projectile that drops its owner on the way, then calls super) runs on 1.21.1's
 * portal travel: the class gets {@code changeDimension(DimensionTransition)}, and the override's super call travels with the transition the bridge was
 * entered with instead of calling back through the bridge.
 */
class ChangeDimensionBridge1201Test implements Opcodes {
    private static final String OLD = "(Lnet/minecraft/server/level/ServerLevel;)Lnet/minecraft/world/entity/Entity;";
    private static final String NEW = "(Lnet/minecraft/world/level/portal/DimensionTransition;)Lnet/minecraft/world/entity/Entity;";
    private static final String SUPER = "net/minecraft/world/entity/projectile/ThrowableItemProjectile";

    @Test
    void theOverrideIsBridgedAndItsSuperCallKeepsTheTransition() {
        ClassNode pearl = new ClassNode();
        pearl.version = V17;
        pearl.access = ACC_PUBLIC;
        pearl.name = "test/CustomPearl";
        pearl.superName = SUPER;
        pearl.interfaces = new ArrayList<>();
        MethodNode m = new MethodNode(ACC_PUBLIC, "changeDimension", OLD, null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, SUPER, "changeDimension", OLD, false));
        m.instructions.add(new InsnNode(ARETURN));
        m.maxStack = 2;
        m.maxLocals = 2;
        pearl.methods.add(m);

        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(pearl);
        Mc1201Migration.apply(pearl, h);

        MethodNode bridge = null;
        for (MethodNode x : pearl.methods) if (x.name.equals("changeDimension") && x.desc.equals(NEW)) bridge = x;
        assertNotNull(bridge, "the 1.21.1-shaped method portal travel calls");

        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof MethodInsnNode call) calls.add(call.getOpcode() + " " + call.owner + "." + call.name + call.desc);
        }
        assertEquals(List.of(
                INVOKESTATIC + " org/kylepitcock/legacyconnector/v1_20_1/migrate/MigrateContext.transition(Lnet/minecraft/world/entity/Entity;"
                        + "Lnet/minecraft/server/level/ServerLevel;)Lnet/minecraft/world/level/portal/DimensionTransition;",
                INVOKESPECIAL + " " + SUPER + ".changeDimension" + NEW), calls);
        boolean remembers = false;
        for (AbstractInsnNode in : bridge.instructions) {
            if (in instanceof MethodInsnNode call && call.name.equals("remember")) remembers = true;
        }
        assertTrue(remembers, "the bridge remembers the transition for the super call");
    }
}
