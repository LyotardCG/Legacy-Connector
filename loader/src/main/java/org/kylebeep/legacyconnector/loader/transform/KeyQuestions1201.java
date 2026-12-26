package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * {@code InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), key)} in a mod's code, as MCreator writes a "key is pressed" test into procedures that
 * a server runs too. Both calls go to {@code HeldKeys1201}, which answers the same on a client and "not pressed" on a dedicated server, where the game's client classes
 * cannot be loaded. Runs after the names are Mojang's; the stack at every branch target stays the same.
 */
final class KeyQuestions1201 {
    private static final String HELPER = "org/kylebeep/legacyconnector/v1_20_1/migrate/HeldKeys1201";
    private static final String MINECRAFT = "net/minecraft/client/Minecraft", WINDOW = "com/mojang/blaze3d/platform/Window", KEYS = "com/mojang/blaze3d/platform/InputConstants";

    private KeyQuestions1201() {}

    /** Rewrites the class; returns the number of key questions. */
    static int apply(ClassNode node) {
        int questions = 0;
        for (MethodNode m : node.methods) {
            List<MethodInsnNode> asked = new ArrayList<>(), windows = new ArrayList<>();
            for (AbstractInsnNode in : m.instructions) {
                if (is(in, Opcodes.INVOKESTATIC, KEYS, "isKeyDown", "(JI)Z")) asked.add((MethodInsnNode) in);
                else if (is(in, Opcodes.INVOKESTATIC, MINECRAFT, "getInstance", "()L" + MINECRAFT + ";")) windows.add((MethodInsnNode) in);
            }
            if (asked.isEmpty()) continue;
            for (MethodInsnNode first : windows) {
                AbstractInsnNode second = next(first), third = second == null ? null : next(second);
                if (!is(second, Opcodes.INVOKEVIRTUAL, MINECRAFT, "getWindow", "()L" + WINDOW + ";") || !is(third, Opcodes.INVOKEVIRTUAL, WINDOW, "getWindow", "()J")) continue;
                m.instructions.remove(second);
                m.instructions.remove(third);
                m.instructions.set(first, new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "window", "()J", false));
            }
            for (MethodInsnNode call : asked) call.owner = HELPER;
            questions += asked.size();
        }
        return questions;
    }

    private static boolean is(AbstractInsnNode in, int opcode, String owner, String name, String desc) {
        return in instanceof MethodInsnNode c && c.getOpcode() == opcode && c.owner.equals(owner) && c.name.equals(name) && c.desc.equals(desc);
    }

    /** The next instruction behind labels and line numbers; a frame (a branch target) is one of its own. */
    private static AbstractInsnNode next(AbstractInsnNode in) {
        AbstractInsnNode n = in.getNext();
        while (n instanceof LabelNode || n instanceof LineNumberNode) n = n.getNext();
        return n;
    }
}
