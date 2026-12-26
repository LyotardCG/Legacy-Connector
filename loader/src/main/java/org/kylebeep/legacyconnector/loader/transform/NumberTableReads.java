package org.kylebeep.legacyconnector.loader.transform;

import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SourceInterpreter;
import org.objectweb.asm.tree.analysis.SourceValue;

/**
 * A block's number was below 4096 and an item's below 32000 up to 1.12.2, so mods keep tables of that length and read them with
 * {@code table[Block.getIdFromBlock(block)]} without a check ({@code StatList.mineBlockStatArray} of the game itself is read that way). A modern block
 * of another mod has a larger number, and the read threw in the middle of a click or while a block was broken.
 *
 * <p>Rule. A read of an array element whose index is (by data flow within the method) such a number answers what an empty place of the table holds
 * (0, false or null) for a number the old game could not have; every other index behaves as before, a too short table included. Element assignments and
 * numbers kept in a field or passed to another method are not followed. Runs after {@link ShimLinker}.</p>
 */
public final class NumberTableReads {
    private NumberTableReads() {}

    static final String HELPER = "org/kylebeep/legacyconnector/core/NumberTables";
    private static final Map<Integer, String> READS = Map.of(Opcodes.BALOAD, "I", Opcodes.CALOAD, "C", Opcodes.SALOAD, "S", Opcodes.IALOAD, "I",
            Opcodes.LALOAD, "J", Opcodes.FALOAD, "F", Opcodes.DALOAD, "D", Opcodes.AALOAD, "Ljava/lang/Object;");

    /** Number of reads rewritten in the class; {@code prefix} is the shim's package. */
    public static int apply(ClassNode node, String prefix) {
        int changed = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || !candidate(m, prefix)) continue;
            Frame<SourceValue>[] frames;
            try {
                frames = new Analyzer<>(new Origins()).analyze(node.name, m);
            } catch (AnalyzerException | RuntimeException e) {
                continue;
            }
            AbstractInsnNode[] insns = m.instructions.toArray();
            for (int i = 0; i < insns.length; i++) {
                Frame<SourceValue> f = frames[i];
                int op = insns[i].getOpcode();
                if (f == null || !READS.containsKey(op)) continue;
                int limit = limit(f.getStack(f.getStackSize() - 1).insns, prefix);
                if (limit == 0) continue;
                String element = null;
                if (op == Opcodes.AALOAD && (element = element(f.getStack(f.getStackSize() - 2).insns)) == null) continue;
                InsnList now = new InsnList();
                now.add(new LdcInsnNode(limit));
                String array = op == Opcodes.BALOAD ? "Ljava/lang/Object;" : "[" + READS.get(op); // baload reads byte[] and boolean[]
                now.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, op == Opcodes.BALOAD ? "byteAt" : "at", "(" + array + "II)" + READS.get(op), false));
                if (element != null) now.add(new TypeInsnNode(Opcodes.CHECKCAST, element));
                m.instructions.insert(insns[i], now);
                m.instructions.remove(insns[i]);
                m.maxStack++;
                changed++;
            }
        }
        return changed;
    }

    /** What a {@code checkcast} takes for an element of the array these instructions gave, or null when they do not tell one type. */
    private static String element(Set<AbstractInsnNode> sources) {
        String found = null;
        for (AbstractInsnNode s : sources) {
            String desc = s instanceof FieldInsnNode f ? f.desc : s instanceof MethodInsnNode c ? Type.getReturnType(c.desc).getDescriptor() : null;
            if (desc == null || !desc.startsWith("[") || found != null && !found.equals(desc)) return null;
            found = desc;
        }
        return found == null ? null : Type.getType(found.substring(1)).getInternalName();
    }

    /** The first number the old game did not have, 0 when the index is something else (too). */
    private static int limit(Set<AbstractInsnNode> sources, String prefix) {
        int limit = 0;
        for (AbstractInsnNode s : sources) {
            int one = numberOf(s, prefix);
            if (one == 0) return 0;
            limit = Math.max(limit, one);
        }
        return limit;
    }

    private static int numberOf(AbstractInsnNode i, String prefix) {
        if (!(i instanceof MethodInsnNode c) || c.getOpcode() != Opcodes.INVOKESTATIC || !c.owner.startsWith(prefix)) return 0;
        return c.name.equals("getIdFromBlock") && c.owner.equals(prefix + "net/minecraft/block/Block") ? 4096
                : c.name.equals("getIdFromItem") && c.owner.equals(prefix + "net/minecraft/item/Item") ? 32000 : 0;
    }

    private static boolean candidate(MethodNode m, String prefix) {
        boolean number = false, read = false;
        for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            number |= numberOf(i, prefix) != 0;
            read |= READS.containsKey(i.getOpcode());
        }
        return number && read;
    }

    /** Follows values through locals and stack copies to the instruction that made them. */
    private static final class Origins extends SourceInterpreter {
        Origins() {
            super(Opcodes.ASM9);
        }

        @Override
        public SourceValue copyOperation(AbstractInsnNode insn, SourceValue value) {
            return value;
        }
    }
}
