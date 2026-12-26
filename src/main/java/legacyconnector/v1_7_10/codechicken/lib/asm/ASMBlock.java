package legacyconnector.v1_7_10.codechicken.lib.asm;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.google.common.collect.ImmutableMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;

/** A piece of code read from a mod's {@code .asm} file (see {@link ASMReader}): its instructions and the names of its labels. */
public class ASMBlock {
    public InsnListSection list;
    private BiMap<String, LabelNode> labels;

    public ASMBlock(InsnListSection list, BiMap<String, LabelNode> labels) {
        this.list = list;
        this.labels = labels;
    }

    public ASMBlock(InsnListSection list) {
        this(list, HashBiMap.create());
    }

    public ASMBlock(InsnList list) {
        this(new InsnListSection(list));
    }

    public ASMBlock() {
        this(new InsnListSection());
    }

    public LabelNode getOrAdd(String s) {
        return this.labels.computeIfAbsent(s, k -> new LabelNode());
    }

    /** The label of that name, or null. */
    public LabelNode get(String s) {
        return this.labels.get(s);
    }

    /**
     * Points everything of this block that names a key of the map to its value: jumps, switches, frames and the labels themselves.
     *
     * @param usedLabels labels standing in another list already, which this block must not hold as well
     */
    public void replaceLabels(Map<LabelNode, LabelNode> labelMap, Set<LabelNode> usedLabels) {
        for (AbstractInsnNode insn : this.list) {
            switch (insn.getType()) {
                case AbstractInsnNode.JUMP_INSN, AbstractInsnNode.TABLESWITCH_INSN, AbstractInsnNode.LOOKUPSWITCH_INSN, AbstractInsnNode.FRAME ->
                        this.list.replace(insn, insn.clone(labelMap));
                case AbstractInsnNode.LABEL -> {
                    AbstractInsnNode other = insn.clone(labelMap);
                    if (other == insn) continue;
                    if (usedLabels.contains(other)) throw new IllegalStateException("LabelNode cannot be a part of two InsnLists");
                    this.list.replace(insn, other);
                }
                default -> { }
            }
        }
        for (Map.Entry<LabelNode, LabelNode> e : labelMap.entrySet()) {
            String name = this.labels.inverse().get(e.getKey());
            if (name != null) this.labels.put(name, e.getValue());
        }
    }

    public void replaceLabels(Map<LabelNode, LabelNode> labelMap) {
        replaceLabels(labelMap, Set.of());
    }

    public void replaceLabel(String s, LabelNode l) {
        LabelNode old = get(s);
        if (old != null) replaceLabels(ImmutableMap.of(old, l));
    }

    /** Takes over the other block's labels of the same names, so that jumps of this one lead into the code around the other. */
    public ASMBlock mergeLabels(ASMBlock other) {
        if (this.labels.isEmpty() || other.labels.isEmpty()) return this;
        // every label of this list has to be in the map: cloning an instruction reads all its labels from it
        HashMap<LabelNode, LabelNode> labelMap = this.list.identityLabelMap();
        for (Map.Entry<String, LabelNode> e : other.labels.entrySet()) {
            LabelNode old = this.labels.get(e.getKey());
            if (old != null) labelMap.put(old, e.getValue());
        }
        Set<LabelNode> used = new HashSet<>();
        for (AbstractInsnNode insn = other.list.list.getFirst(); insn != null; insn = insn.getNext()) if (insn instanceof LabelNode l) used.add(l);
        replaceLabels(labelMap, used);
        return this;
    }

    /** As {@link #mergeLabels}, but the other block's instructions are taken out of their list first. */
    public ASMBlock pullLabels(ASMBlock other) {
        other.list.remove();
        return mergeLabels(other);
    }

    public ASMBlock copy() {
        Map<LabelNode, LabelNode> clones = this.list.cloneLabels();
        BiMap<String, LabelNode> names = HashBiMap.create();
        for (Map.Entry<String, LabelNode> e : this.labels.entrySet()) names.put(e.getKey(), clones.get(e.getValue()));
        return new ASMBlock(this.list.copy(clones), names);
    }

    /** The place {@code found}, which this block matches, as a block: this block's label names on the labels found there. */
    public ASMBlock applyLabels(InsnListSection found) {
        ASMBlock out = new ASMBlock(found);
        if (this.labels.isEmpty()) return out;
        Set<LabelNode> flowHere = this.labels.values();
        Set<LabelNode> flowThere = InsnComparator.getControlFlowLabels(found);
        Map<LabelNode, LabelNode> labelMap = new HashMap<>();
        int i = 0;
        int k = 0;
        while (i < this.list.size() && k < found.size()) {
            AbstractInsnNode here = this.list.get(i);
            if (!InsnComparator.insnImportant(here, flowHere)) {
                i++;
                continue;
            }
            AbstractInsnNode there = found.get(k);
            if (!InsnComparator.insnImportant(there, flowThere)) {
                k++;
                continue;
            }
            if (here.getOpcode() != there.getOpcode()) throw new IllegalArgumentException("Lists do not match:\n" + this.list + "\n\n" + found);
            if (here instanceof JumpInsnNode j) labelMap.put(j.label, ((JumpInsnNode) there).label);
            else if (here instanceof LabelNode l) labelMap.put(l, (LabelNode) there);
            i++;
            k++;
        }
        for (Map.Entry<String, LabelNode> e : this.labels.entrySet()) out.labels.put(e.getKey(), labelMap.get(e.getValue()));
        return out;
    }

    public InsnList rawListCopy() {
        return this.list.copy().list;
    }
}
