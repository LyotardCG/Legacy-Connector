package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Beta's world was 128 blocks high, so mods kept heights in {@code byte} loop counters ({@code for (byte y = low; y <= high; y++)}).
 * The layer's world is taller: a bound of 127 (a scan clamped to Beta's top, starting from ground the modern terrain put above
 * Beta's) can never be passed by a byte, which wraps from 127 to -128 and loops forever on the generation thread. Such a counter is
 * kept as an int instead: below 128 nothing changes, and the loop ends where its bound says.
 *
 * <p>Only a counter step that jumps straight back to a loop header comparing the same local is changed
 * ({@code iload n; iconst_1; iadd; i2b; istore n; goto header} with {@code header: iload n; ...; if_icmp..}): a byte a mod wraps on
 * purpose (a rolling id, a packed value) is not a loop counter and keeps its narrowing.</p>
 */
final class ByteLoopCounter {
    private ByteLoopCounter() {}

    /** Number of byte loop counter steps widened. */
    static int apply(ClassNode node) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions.size() == 0) continue;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() != Opcodes.I2B) continue;
                AbstractInsnNode add = real(insn.getPrevious(), false), step = add == null ? null : real(add.getPrevious(), false);
                AbstractInsnNode load = step == null ? null : real(step.getPrevious(), false);
                AbstractInsnNode store = real(insn.getNext(), true), jump = store == null ? null : real(store.getNext(), true);
                if (add == null || (add.getOpcode() != Opcodes.IADD && add.getOpcode() != Opcodes.ISUB)) continue;
                if (step == null || !unitConstant(step)) continue;
                if (!(load instanceof VarInsnNode l) || l.getOpcode() != Opcodes.ILOAD) continue;
                if (!(store instanceof VarInsnNode s) || s.getOpcode() != Opcodes.ISTORE || s.var != l.var) continue;
                if (!(jump instanceof JumpInsnNode g) || g.getOpcode() != Opcodes.GOTO) continue;
                if (!comparesLocal(g.label, l.var)) continue;
                AbstractInsnNode next = insn.getNext();
                m.instructions.set(insn, new InsnNode(Opcodes.NOP));
                insn = next == null ? m.instructions.getLast() : next.getPrevious();
                n++;
            }
        }
        return n;
    }

    private static boolean unitConstant(AbstractInsnNode insn) {
        return insn.getOpcode() == Opcodes.ICONST_1 || insn.getOpcode() == Opcodes.ICONST_M1;
    }

    /** The loop header at {@code label}: loads {@code var}, then (after at most a few operand loads) compares it with if_icmp... */
    private static boolean comparesLocal(LabelNode label, int var) {
        AbstractInsnNode first = real(label.getNext(), true);
        if (!(first instanceof VarInsnNode v) || v.getOpcode() != Opcodes.ILOAD || v.var != var) return false;
        AbstractInsnNode insn = first.getNext();
        for (int i = 0; insn != null && i < 6; insn = insn.getNext()) {
            if (insn instanceof LabelNode || insn instanceof LineNumberNode || insn instanceof FrameNode) continue;
            int op = insn.getOpcode();
            if (op >= Opcodes.IF_ICMPEQ && op <= Opcodes.IF_ICMPLE) return true;
            if (op >= Opcodes.IFEQ && op <= Opcodes.IFLE) return true;
            if (insn instanceof JumpInsnNode || op == Opcodes.GOTO) return false;
            i++;
        }
        return false;
    }

    /** The nearest instruction that is not a label, line number or frame, walking forward or backward. */
    private static AbstractInsnNode real(AbstractInsnNode insn, boolean forward) {
        while (insn != null && (insn instanceof LabelNode || insn instanceof LineNumberNode || insn instanceof FrameNode))
            insn = forward ? insn.getNext() : insn.getPrevious();
        return insn;
    }
}
