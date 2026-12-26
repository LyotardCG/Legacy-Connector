package legacyconnector.v1_7_10.codechicken.lib.asm;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LookupSwitchInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.TableSwitchInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * CodeChickenLib's search for a sequence of instructions (the needle) in a method. Line numbers, frames and labels nothing jumps to are skipped, and an
 * operand can be left open: variable or number -1, constant null, type {@code *}.
 */
public class InsnComparator {
    public static boolean varInsnEqual(VarInsnNode a, VarInsnNode b) {
        return a.var == b.var || a.var == -1 || b.var == -1;
    }

    public static boolean methodInsnEqual(MethodInsnNode a, MethodInsnNode b) {
        return a.name.equals(b.name) && a.desc.equals(b.desc) && a.owner.equals(b.owner);
    }

    public static boolean fieldInsnEqual(FieldInsnNode a, FieldInsnNode b) {
        return a.name.equals(b.name) && a.desc.equals(b.desc) && a.owner.equals(b.owner);
    }

    public static boolean ldcInsnEqual(LdcInsnNode a, LdcInsnNode b) {
        return a.cst == null || b.cst == null || a.cst.equals(b.cst);
    }

    public static boolean typeInsnEqual(TypeInsnNode a, TypeInsnNode b) {
        return a.desc.equals(b.desc) || a.desc.equals("*") || b.desc.equals("*");
    }

    public static boolean iincInsnEqual(IincInsnNode a, IincInsnNode b) {
        return a.var == b.var && a.incr == b.incr;
    }

    public static boolean intInsnEqual(IntInsnNode a, IntInsnNode b) {
        return a.operand == b.operand || a.operand == -1 || b.operand == -1;
    }

    public static boolean insnEqual(AbstractInsnNode a, AbstractInsnNode b) {
        if (a.getOpcode() != b.getOpcode()) return false;
        if (a instanceof VarInsnNode x && b instanceof VarInsnNode y) return varInsnEqual(x, y);
        if (a instanceof MethodInsnNode x && b instanceof MethodInsnNode y) return methodInsnEqual(x, y);
        if (a instanceof FieldInsnNode x && b instanceof FieldInsnNode y) return fieldInsnEqual(x, y);
        if (a instanceof LdcInsnNode x && b instanceof LdcInsnNode y) return ldcInsnEqual(x, y);
        if (a instanceof TypeInsnNode x && b instanceof TypeInsnNode y) return typeInsnEqual(x, y);
        if (a instanceof IincInsnNode x && b instanceof IincInsnNode y) return iincInsnEqual(x, y);
        if (a instanceof IntInsnNode x && b instanceof IntInsnNode y) return intInsnEqual(x, y);
        return true;
    }

    /** False for what does not run: lines, frames, and labels that are not in the set. */
    public static boolean insnImportant(AbstractInsnNode insn, Set<LabelNode> controlFlowLabels) {
        return switch (insn.getType()) {
            case AbstractInsnNode.LABEL -> controlFlowLabels.contains(insn);
            case AbstractInsnNode.LINE, AbstractInsnNode.FRAME -> false;
            default -> true;
        };
    }

    public static Set<LabelNode> getControlFlowLabels(InsnListSection section) {
        return getControlFlowLabels(section.list);
    }

    /** The labels a jump or a switch of the list goes to. */
    public static Set<LabelNode> getControlFlowLabels(InsnList list) {
        Set<LabelNode> labels = new HashSet<>();
        for (AbstractInsnNode insn = list.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof JumpInsnNode j) {
                labels.add(j.label);
            } else if (insn instanceof TableSwitchInsnNode s) {
                labels.add(s.dflt);
                labels.addAll(s.labels);
            } else if (insn instanceof LookupSwitchInsnNode s) {
                labels.add(s.dflt);
                labels.addAll(s.labels);
            }
        }
        return labels;
    }

    public static InsnList getImportantList(InsnList list) {
        return getImportantList(new InsnListSection(list)).list;
    }

    /** A copy without the parts that do not run; it keeps the labels themselves. */
    public static InsnListSection getImportantList(InsnListSection section) {
        if (section.size() == 0) return section;
        Set<LabelNode> flow = getControlFlowLabels(section);
        var same = section.identityLabelMap();
        InsnListSection out = new InsnListSection();
        for (AbstractInsnNode insn : section) if (insnImportant(insn, flow)) out.add(insn.clone(same));
        return out;
    }

    /** The section of the haystack, from its start, that the whole needle matches, or null. */
    public static InsnListSection matches(InsnListSection haystack, InsnListSection needle, Set<LabelNode> controlFlowLabels) {
        int found = 0;
        int at = 0;
        while (found < needle.size()) {
            if (at >= haystack.size()) return null;
            AbstractInsnNode insn = haystack.get(at++);
            if (!insnImportant(insn, controlFlowLabels)) continue;
            if (!insnEqual(insn, needle.get(found++))) return null;
        }
        return haystack.take(at);
    }

    public static List<InsnListSection> find(InsnList haystack, InsnListSection needle) {
        return find(new InsnListSection(haystack), needle);
    }

    /** Every place the needle matches, none overlapping another. */
    public static List<InsnListSection> find(InsnListSection haystack, InsnListSection needle) {
        List<InsnListSection> out = new ArrayList<>();
        if (needle.size() == 0) return out;
        Set<LabelNode> flow = getControlFlowLabels(haystack);
        int at = 0;
        while (haystack.size() - at >= needle.size()) {
            InsnListSection match = matches(haystack.drop(at), needle, flow);
            if (match != null) out.add(match);
            at += match == null ? 1 : match.size();
        }
        return out;
    }

    public static InsnListSection findOnce(InsnList haystack, InsnListSection needle) {
        return findOnce(new InsnListSection(haystack), needle);
    }

    public static InsnListSection findOnce(InsnListSection haystack, InsnListSection needle) {
        List<InsnListSection> found = find(haystack, needle);
        if (found.size() != 1) throw new RuntimeException("Needle found " + found.size() + " times in Haystack:\n" + haystack + "\n\n" + needle);
        return found.get(0);
    }

    public static List<InsnListSection> findN(InsnList haystack, InsnListSection needle) {
        return findN(new InsnListSection(haystack), needle);
    }

    public static List<InsnListSection> findN(InsnListSection haystack, InsnListSection needle) {
        List<InsnListSection> found = find(haystack, needle);
        if (found.isEmpty()) throw new RuntimeException("Needle not found in Haystack:\n" + haystack + "\n\n" + needle);
        return found;
    }
}
