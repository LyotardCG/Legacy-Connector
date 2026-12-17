package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** #544: Forge's AttributeModifier(UUID, Supplier, double, Operation) and the removed HealthBoostMobEffect superclass. */
class Round544Test implements Opcodes {
    private static ClassNode cls(String name, String sup) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = sup;
        return n;
    }

    private static void apply(ClassNode n) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h);
    }

    @Test
    void supplierNamedAttributeModifierGoesThroughTheHelper() {
        ClassNode n = cls("mod/Effect", "java/lang/Object");
        MethodNode m = new MethodNode(ACC_PUBLIC, "make", "(Ljava/util/UUID;Ljava/util/function/Supplier;)Ljava/lang/Object;", null, null);
        m.instructions.add(new TypeInsnNode(NEW, "net/minecraft/world/entity/ai/attributes/AttributeModifier"));
        m.instructions.add(new InsnNode(DUP));
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new VarInsnNode(ALOAD, 2));
        m.instructions.add(new InsnNode(DCONST_0));
        m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, "net/minecraft/world/entity/ai/attributes/AttributeModifier", "<init>",
                "(Ljava/util/UUID;Ljava/util/function/Supplier;DLnet/minecraft/world/entity/ai/attributes/AttributeModifier$Operation;)V", false));
        m.instructions.add(new InsnNode(ARETURN));
        m.maxStack = 8;
        m.maxLocals = 3;
        n.methods.add(m);
        apply(n);
        boolean helper = false;
        for (var in : m.instructions) if (in instanceof MethodInsnNode c) {
            if (c.name.equals("<init>")) throw new AssertionError("constructor left");
            if (c.owner.endsWith("migrate/HolderCompat") && c.name.equals("newModifier2")) helper = true;
        }
        assertEquals(true, helper);
    }

    @Test
    void healthBoostClassRowPointsAtTheStandIn() throws Exception {
        try (var in = ForwardStage.D_1201.open("mc-classes.tsv")) {
            String t = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            assertEquals(true, t.contains("net/minecraft/world/effect/HealthBoostMobEffect\torg/kylepitcock/legacyconnector/v1_20_1/migrate/LegacyHealthBoostMobEffect"));
        }
    }
}
