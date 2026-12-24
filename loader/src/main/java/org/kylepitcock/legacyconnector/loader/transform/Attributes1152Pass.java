package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Forward stage A0 (1.15.2): Minecraft 1.15's {@code LivingEntity} constructor called the overridable {@code registerAttributes()}, where a mod's entity
 * registered and set its attributes (max health, attack damage, ...). 1.16 builds the attribute map from the type's supplier and never calls the method,
 * so the mod's values were lost. A living entity class of the jar that declares {@code registerAttributes()V} gets, at the end of each constructor, a
 * call of it, once per object ({@code Mobs1152.attributesOnce}: the innermost constructor that finishes runs it, as 1.15's single call). The type's
 * supplier holds every attribute ({@code Attributes1152}), so the mod's {@code registerAttribute}/{@code setBaseValue} find an instance.
 */
final class Attributes1152Pass {
    private Attributes1152Pass() {}

    static final String LIVING = "net/minecraft/world/entity/LivingEntity";
    static final String HELPER = "org/kylepitcock/legacyconnector/v1_15_2/migrate/Mobs1152";

    static int apply(ClassNode node, Mc1201Hierarchy h) {
        if ((node.access & Opcodes.ACC_INTERFACE) != 0) return 0;
        MethodNode own = null;
        for (MethodNode m : node.methods) {
            if (m.name.equals("registerAttributes") && m.desc.equals("()V") && (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) == 0) own = m;
        }
        if (own == null || !h.isSubclassOf(node.name, LIVING)) return 0;
        int n = 0;
        for (MethodNode m : node.methods) {
            if (!m.name.equals("<init>")) continue;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (in.getOpcode() != Opcodes.RETURN) continue;
                LabelNode skip = new LabelNode();
                InsnList il = new InsnList();
                il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "attributesOnce", "(Ljava/lang/Object;)Z", false));
                il.add(new JumpInsnNode(Opcodes.IFEQ, skip));
                il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "registerAttributes", "()V", false));
                il.add(skip);
                m.instructions.insertBefore(in, il);
                m.maxStack = Math.max(m.maxStack, 1);
                n++;
            }
        }
        return n;
    }
}
