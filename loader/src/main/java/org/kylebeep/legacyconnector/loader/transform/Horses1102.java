package org.kylebeep.legacyconnector.loader.transform;

import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Up to 1.10.2 {@code EntityHorse} was also every donkey, mule, zombie and skeleton horse; 1.11 gave each its own class beside {@code EntityHorse}. In jars
 * of those versions {@code instanceof EntityHorse} asks for any of them, and a cast gives the animal as an {@code EntityHorse}
 * ({@code EntityHorse.mcc$isAnyHorse}, {@code mcc$anyHorse}). Class literals stay the plain horse: mods name the class to spawn or register it.
 */
public final class Horses1102 {
    private Horses1102() {}

    /** @return the number of type checks and casts changed */
    public static int apply(ClassNode node, Hierarchy h, LegacyVersion source) {
        if (source == null || !source.forwardTableIds().contains(LegacyVersion.V1_10_2.id())) return 0; // 1.10.2 and the older sources chained on it
        String horse = h.relocate("net/minecraft/entity/passive/EntityHorse");
        int count = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (!(insn instanceof TypeInsnNode t) || !t.desc.equals(horse)) continue;
                if (t.getOpcode() == Opcodes.INSTANCEOF) {
                    MethodInsnNode call = new MethodInsnNode(Opcodes.INVOKESTATIC, horse, "mcc$isAnyHorse", "(Ljava/lang/Object;)Z", false);
                    m.instructions.set(t, call);
                    insn = call;
                    count++;
                } else if (t.getOpcode() == Opcodes.CHECKCAST) {
                    m.instructions.insertBefore(t, new MethodInsnNode(Opcodes.INVOKESTATIC, horse, "mcc$anyHorse", "(Ljava/lang/Object;)Ljava/lang/Object;", false));
                    count++;
                }
            }
        }
        return count;
    }
}
