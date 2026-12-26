package legacyconnector.v1_6_4.facade.codechicken.lib.asm;

import com.google.common.collect.HashMultimap;
import legacyconnector.v1_6_4.codechicken.lib.asm.ASMHelper$MethodAltercator;
import legacyconnector.v1_6_4.codechicken.lib.asm.InstructionComparator;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodNode;

/** Facade of the 1.7.10 shim's {@code ASMHelper} for 1.6.4 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class ASMHelper {
    private ASMHelper() {}

    /** The class with the edits listed under its name; a listed method that is not there is an error. */
    public static byte[] alterMethods(String name, byte[] bytes, HashMultimap altercators) {
        if (!altercators.containsKey(name)) return bytes;
        ClassNode node = legacyconnector.v1_7_10.codechicken.lib.asm.ASMHelper.createClassNode(bytes);
        for (Object o : altercators.get(name)) {
            ASMHelper$MethodAltercator edit = (ASMHelper$MethodAltercator) o;
            MethodNode method = legacyconnector.v1_7_10.codechicken.lib.asm.ASMHelper.findMethod(edit.method, node);
            if (method == null) throw new RuntimeException("Method not found: " + edit.method);
            edit.alter(method);
        }
        return legacyconnector.v1_7_10.codechicken.lib.asm.ASMHelper.createBytes(node, ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
    }

    /** The instructions as text, one a line. */
    public static String printInsnList(InsnList insns) {
        return legacyconnector.v1_7_10.codechicken.lib.asm.ASMHelper.toString(insns);
    }

    /** Takes the instructions of the section out of the list. */
    public static void removeBlock(InsnList insns, InstructionComparator.InsnListSection block) {
        AbstractInsnNode insn = block.first;
        while (true) {
            AbstractInsnNode next = insn.getNext();
            insns.remove(insn);
            if (insn == block.last) return;
            insn = next;
        }
    }
}
