package org.kylepitcock.legacyconnector.loader.transform.compat;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Sexmod's idle Luna looks for a fishing spot on every tick until she fishes: up to 150,000 block reads each time while there is no
 * suitable water near, 60% of the server's time with one of them loaded. She now looks once every ten seconds; walking to a spot
 * already found is unchanged.
 */
public final class LunaFishingSearch1122 {
    static final int INTERVAL = 200;

    private LunaFishingSearch1122() {}

    public static void apply(ClassNode node) {
        if (!node.name.equals("com/trolmastercard/sexmod/entity/LunaEntity")) return;
        if (node.fields.stream().noneMatch(f -> f.name.equals("fishingIdleTicks") && f.desc.equals("I"))) return;
        for (var method : node.methods) {
            if (!method.name.equals("findFishingSpot") || !method.desc.equals("()V")) continue;
            LabelNode search = new LabelNode();
            InsnList head = new InsnList();
            head.add(new VarInsnNode(Opcodes.ALOAD, 0));
            head.add(new FieldInsnNode(Opcodes.GETFIELD, node.name, "fishingIdleTicks", "I"));
            head.add(new IntInsnNode(Opcodes.SIPUSH, INTERVAL));
            head.add(new InsnNode(Opcodes.IREM));
            head.add(new JumpInsnNode(Opcodes.IFEQ, search));
            head.add(new InsnNode(Opcodes.RETURN));
            head.add(search);
            head.add(new org.objectweb.asm.tree.FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            method.instructions.insert(head);
            method.maxStack = Math.max(method.maxStack, 2);
        }
    }
}
