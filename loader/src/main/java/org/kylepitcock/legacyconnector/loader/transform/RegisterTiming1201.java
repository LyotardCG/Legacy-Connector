package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A register event handler that reads nothing of the event but its key uses the event as a clock: Forge posted the block event first, so such a
 * handler that waits for, say, the fluid event ran once every block was registered (a block-set library of 1.19.2 builds its wood types and registers
 * the blocks other mods queued at the block event then). NeoForge posts fluids, sound and game events before blocks. Each such key read becomes
 * {@code RegisterOrder1201.timingKey}, which gives the handler that event again after the block event (see that class).
 * <p>
 * Only a method whose every use of its {@code RegisterEvent} parameter is a {@code getRegistryKey()} call on it, and which calls no {@code register}
 * method itself, qualifies: a handler that registers through the event or a registry, or hands the event on, keeps NeoForge's place.
 */
final class RegisterTiming1201 {
    static final String EVENT = "net/neoforged/neoforge/registries/RegisterEvent";
    static final String HELPER = "org/kylepitcock/legacyconnector/v1_20_1/RegisterOrder1201";
    static final String KEY_DESC = "()Lnet/minecraft/resources/ResourceKey;";

    private RegisterTiming1201() {}

    static int apply(ClassNode node) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            int slot = (m.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
            for (Type t : Type.getArgumentTypes(m.desc)) {
                if (t.getSort() == Type.OBJECT && t.getInternalName().equals(EVENT)) n += rewrite(m, slot);
                slot += t.getSize();
            }
        }
        return n;
    }

    /** Rewrites the key reads of the event in {@code slot} when they are its only uses; the number rewritten. */
    private static int rewrite(MethodNode m, int slot) {
        int reads = 0;
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof IincInsnNode i && i.var == slot) return 0;
            if (!(in instanceof VarInsnNode v) || v.var != slot) continue;
            if (v.getOpcode() != Opcodes.ALOAD || !isKeyRead(v.getNext())) return 0; // stored over, or used another way
            reads++;
        }
        if (reads == 0) return 0;
        // a handler that registers something itself at the event it waits for (a fluid through the registry, not the event) keeps NeoForge's place:
        // translated fluid blocks need their fluid when they are built
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c && c.name.equals("register")) return 0;
        for (AbstractInsnNode in : m.instructions) {
            if (!(in instanceof VarInsnNode v) || v.var != slot) continue;
            m.instructions.set(v.getNext(), new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "timingKey", "(L" + EVENT + ";)Lnet/minecraft/resources/ResourceKey;", false));
        }
        return reads;
    }

    private static boolean isKeyRead(AbstractInsnNode in) {
        return in instanceof MethodInsnNode c && c.getOpcode() == Opcodes.INVOKEVIRTUAL && c.owner.equals(EVENT) && c.name.equals("getRegistryKey")
                && c.desc.equals(KEY_DESC);
    }
}
