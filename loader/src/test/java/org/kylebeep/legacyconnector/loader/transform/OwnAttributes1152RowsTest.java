package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A 1.15 mod's own attribute is remembered when it is made, and asked for through a map that is there while its entity is constructed. */
class OwnAttributes1152RowsTest implements Opcodes {
    private static final String P = "net/minecraft/world/entity/ai/attributes/", LIVING = "net/minecraft/world/entity/LivingEntity";

    @Test
    void theCallsOfAMod() {
        for (String source : List.of("1.14.4", "1.15.2")) {
            MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "f", "(L" + LIVING + ";)V", null, null);
            m.instructions.add(new TypeInsnNode(NEW, P + "RangedAttribute"));
            m.instructions.add(new InsnNode(DUP));
            m.instructions.add(new InsnNode(ACONST_NULL));
            m.instructions.add(new LdcInsnNode("jump"));
            for (int i = 0; i < 3; i++) m.instructions.add(new InsnNode(DCONST_1));
            m.instructions.add(new MethodInsnNode(INVOKESPECIAL, P + "RangedAttribute", "<init>", "(L" + P + "Attribute;Ljava/lang/String;DDD)V", false));
            m.instructions.add(new InsnNode(POP));
            m.instructions.add(new VarInsnNode(ALOAD, 0));
            m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, LIVING, "getAttributes", "()L" + P + "AttributeMap;", false));
            m.instructions.add(new InsnNode(POP));
            m.instructions.add(new VarInsnNode(ALOAD, 0));
            m.instructions.add(new InsnNode(ACONST_NULL));
            m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, LIVING, "getAttribute", "(L" + P + "Attribute;)L" + P + "AttributeInstance;", false));
            m.instructions.add(new InsnNode(POP));
            m.instructions.add(new InsnNode(RETURN));
            m.maxStack = 12;
            m.maxLocals = 1;
            ClassNode node = new ClassNode();
            node.version = V1_8;
            node.access = ACC_PUBLIC;
            node.name = "mod/Attributes";
            node.superName = "java/lang/Object";
            node.methods.add(m);
            Mc1201Hierarchy h = new Mc1201Hierarchy();
            h.add(node);
            Mc1201Migration.apply(node, h, Mc1201Tables.forSource(source));
            assertEquals(List.of("RangedAttribute.<init>(Ljava/lang/String;DDD)V", "OwnAttributes1152.made", "OwnAttributes1152.attributes", "OwnAttributes1152.attribute"),
                    Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> (MethodInsnNode) i)
                            .map(i -> i.owner.replaceAll(".*/", "") + "." + i.name + (i.name.equals("<init>") ? i.desc : "")).toList(), source);
        }
    }
}
