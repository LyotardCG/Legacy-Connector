package legacyconnector.v1_7_10.codechicken.lib.asm;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LookupSwitchInsnNode;
import org.objectweb.asm.tree.TableSwitchInsnNode;
import org.objectweb.asm.util.Textifier;
import org.objectweb.asm.util.TraceMethodVisitor;

/** CodeChickenLib's window on an instruction list: the instructions from {@code start} up to, not including, {@code end}. Edits go to the list. */
public class InsnListSection implements Iterable<AbstractInsnNode> {
    public InsnList list;
    public int start;
    public int end;

    public InsnListSection() {
        this(new InsnList());
    }

    public InsnListSection(InsnList list) {
        this(list, 0, list.size());
    }

    public InsnListSection(InsnList list, int start, int end) {
        this.list = list;
        this.start = start;
        this.end = end;
    }

    /** From one instruction to another, both included. */
    public InsnListSection(InsnList list, AbstractInsnNode first, AbstractInsnNode last) {
        this(list, list.indexOf(first), list.indexOf(last) + 1);
    }

    public int size() {
        return end - start;
    }

    public AbstractInsnNode get(int i) {
        return list.get(start + i);
    }

    public AbstractInsnNode getFirst() {
        return size() == 0 ? null : get(0);
    }

    public AbstractInsnNode getLast() {
        return size() == 0 ? null : get(size() - 1);
    }

    public void setFirst(AbstractInsnNode first) {
        start = list.indexOf(first);
    }

    public void setLast(AbstractInsnNode last) {
        end = list.indexOf(last) + 1;
    }

    public void set(int i, AbstractInsnNode insn) {
        list.set(get(i), insn);
    }

    public void replace(AbstractInsnNode location, AbstractInsnNode insn) {
        list.set(location, insn);
    }

    /** Appends to the end of the whole list and widens the section by one. */
    public void add(AbstractInsnNode insn) {
        list.add(insn);
        end++;
    }

    public void remove(int i) {
        list.remove(get(i));
        end--;
    }

    /** Removes the section's instructions from the list. */
    public void remove() {
        while (size() > 0) remove(size() - 1);
    }

    /** Inserts in front of the section, which moves along and does not grow. */
    public void insertBefore(InsnList insns) {
        int added = insns.size(); // the insertion empties the argument
        if (start < list.size()) list.insertBefore(list.get(start), insns);
        else list.add(insns);
        start += added;
        end += added;
    }

    /** Inserts behind the section, which does not grow. */
    public void insert(InsnList insns) {
        if (end == 0) list.insert(insns);
        else list.insert(list.get(end - 1), insns);
    }

    /** Puts the instructions in place of the section's; the section covers them afterwards. */
    public void replace(InsnList insns) {
        int added = insns.size();
        remove();
        insert(insns);
        end = start + added;
    }

    public InsnListSection slice(int from, int to) {
        return new InsnListSection(list, start + from, start + to);
    }

    public InsnListSection drop(int n) {
        return slice(n, size());
    }

    public InsnListSection take(int n) {
        return slice(0, n);
    }

    /** Narrows the section past the lines, frames and unused labels at both its ends. */
    public InsnListSection trim(Set<LabelNode> controlFlowLabels) {
        while (size() > 0 && !InsnComparator.insnImportant(getFirst(), controlFlowLabels)) start++;
        while (size() > 0 && !InsnComparator.insnImportant(getLast(), controlFlowLabels)) end--;
        return this;
    }

    public void accept(MethodVisitor mv) {
        for (AbstractInsnNode insn : this) insn.accept(mv);
    }

    /** Every label the section defines or names, mapped to itself. */
    public HashMap<LabelNode, LabelNode> identityLabelMap() {
        HashMap<LabelNode, LabelNode> labels = new HashMap<>();
        for (AbstractInsnNode insn : this) {
            if (insn instanceof LabelNode l) {
                labels.put(l, l);
            } else if (insn instanceof JumpInsnNode j) {
                labels.put(j.label, j.label);
            } else if (insn instanceof TableSwitchInsnNode s) {
                labels.put(s.dflt, s.dflt);
                for (LabelNode l : s.labels) labels.put(l, l);
            } else if (insn instanceof LookupSwitchInsnNode s) {
                labels.put(s.dflt, s.dflt);
                for (LabelNode l : s.labels) labels.put(l, l);
            } else if (insn instanceof FrameNode f) {
                frameLabels(f.local, labels);
                frameLabels(f.stack, labels);
            }
        }
        return labels;
    }

    private static void frameLabels(List<Object> types, Map<LabelNode, LabelNode> labels) {
        if (types == null) return;
        for (Object o : types) if (o instanceof LabelNode l) labels.put(l, l);
    }

    /** Every label the section defines or names, mapped to a new one. */
    public Map<LabelNode, LabelNode> cloneLabels() {
        Map<LabelNode, LabelNode> labels = identityLabelMap();
        labels.replaceAll((from, to) -> new LabelNode());
        return labels;
    }

    public InsnListSection copy() {
        return copy(cloneLabels());
    }

    /** The section's instructions in a list of their own, with the labels replaced as the map says. */
    public InsnListSection copy(Map<LabelNode, LabelNode> labels) {
        InsnListSection copy = new InsnListSection();
        for (AbstractInsnNode insn : this) copy.add(insn.clone(labels));
        return copy;
    }

    @Override
    public Iterator<AbstractInsnNode> iterator() {
        return new Iterator<>() {
            private int next;

            @Override
            public boolean hasNext() {
                return next < size();
            }

            @Override
            public AbstractInsnNode next() {
                if (!hasNext()) throw new NoSuchElementException();
                return get(next++);
            }

            @Override
            public void remove() {
                InsnListSection.this.remove(--next);
            }
        };
    }

    @Override
    public String toString() {
        Textifier text = new Textifier();
        accept(new TraceMethodVisitor(text));
        StringWriter out = new StringWriter();
        PrintWriter printer = new PrintWriter(out);
        text.print(printer);
        printer.flush();
        return out.toString();
    }

    public void println() {
        System.out.println(this);
    }
}
