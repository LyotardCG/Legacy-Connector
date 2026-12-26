package legacyconnector.v1_6_4.codechicken.lib.asm;

import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_7_10.codechicken.lib.asm.InsnComparator;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LabelNode;

/** Finds instructions in a method (up to 1.6.4; {@link InsnComparator} took its place). */
public class InstructionComparator {
    /**
     * Every place the needle matches; lines, frames and labels nothing jumps to do not count. Of the places that end at the same instruction the first
     * stays: a search from the unused label in front of a match finds it once more.
     */
    public static List<InsnListSection> insnListFindL(InsnList haystack, InsnList needle) {
        // a switch's default label counts too, which the old library forgot: it passed over the label and matched across it
        Set<LabelNode> flow = InsnComparator.getControlFlowLabels(haystack);
        List<InsnListSection> found = new LinkedList<>();
        for (int start = 0; start <= haystack.size() - needle.size(); start++) {
            InsnListSection match = matchesL(haystack, needle, start, flow);
            if (match != null && found.stream().noneMatch(f -> f.last == match.last)) found.add(match);
        }
        return found;
    }

    private static InsnListSection matchesL(InsnList haystack, InsnList needle, int start, Set<LabelNode> flow) {
        int at = start;
        int matched = 0;
        for (; at < haystack.size() && matched < needle.size(); at++) {
            if (!InsnComparator.insnImportant(haystack.get(at), flow)) continue;
            if (!InsnComparator.insnEqual(haystack.get(at), needle.get(matched++))) return null;
        }
        return matched == needle.size() ? new InsnListSection(haystack, start, at - 1) : null;
    }

    /** Instructions from the first to the last, both included. It holds the instructions themselves, so edits around them do not move it. */
    public static class InsnListSection {
        public AbstractInsnNode first;
        public AbstractInsnNode last;

        public InsnListSection(AbstractInsnNode first, AbstractInsnNode last) {
            this.first = first;
            this.last = last;
        }

        public InsnListSection(InsnList haystack, int start, int end) {
            this(haystack.get(start), haystack.get(end));
        }
    }
}
