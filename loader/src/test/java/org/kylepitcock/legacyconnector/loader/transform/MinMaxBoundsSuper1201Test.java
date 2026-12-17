package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A mod class extending {@code MinMaxBounds} (a class in 1.20.1, an interface in 1.21.1) extends the stand-in, constructor call included. */
class MinMaxBoundsSuper1201Test implements Opcodes {
    private static final String BOUNDS = "net/minecraft/advancements/critereon/MinMaxBounds";
    private static final String STAND_IN = "org/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyMinMaxBounds";

    @Test
    void subclassExtendsTheStandIn() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/MinMaxLongs";
        n.superName = BOUNDS;
        MethodNode init = new MethodNode(ACC_PRIVATE, "<init>", "(Ljava/lang/Long;Ljava/lang/Long;)V", null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new VarInsnNode(ALOAD, 1));
        init.instructions.add(new VarInsnNode(ALOAD, 2));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, BOUNDS, "<init>", "(Ljava/lang/Number;Ljava/lang/Number;)V", false));
        init.instructions.add(new InsnNode(RETURN));
        n.methods.add(init);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h);
        assertEquals(STAND_IN, n.superName);
        MethodInsnNode call = (MethodInsnNode) init.instructions.getLast().getPrevious();
        assertEquals(STAND_IN + ".<init>(Ljava/lang/Number;Ljava/lang/Number;)V", call.owner + "." + call.name + call.desc);
        assertFalse(call.itf);
    }

    @Test
    void theFactoryInterfacesAreTheStandInsOnes() {
        var classes = Mc1201Tables.load().classes;
        assertEquals(STAND_IN + "$BoundsFactory", classes.get(BOUNDS + "$BoundsFactory"));
        assertEquals(STAND_IN + "$BoundsFromReaderFactory", classes.get(BOUNDS + "$BoundsFromReaderFactory"));
    }
}
