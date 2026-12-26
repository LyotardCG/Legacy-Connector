package org.kylebeep.legacyconnector.loader.fabric.compat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Fabric-ASM, the library mods nest to add constants to the game's enums. A mod names the constructor of 1.20.1, and the library writes calls of it into the enum's
 * static initializer without looking: an enum whose constructor 1.21.1 changed ({@code Pose}) fails to load, and the game with it. The library's enum step asks the
 * layer first ({@code EnumExtensions.fit}), which adds a constructor of the old shape, or says that the constants stay away.
 */
public final class FabricAsmEnums {
    static final String EXTENDER = "com/chocohead/mm/EnumExtender", ADDER = "com/chocohead/mm/api/EnumAdder";
    private static final String NODE = "org/objectweb/asm/tree/ClassNode", HELPER = "org/kylebeep/legacyconnector/fabric/v1_20_1/EnumExtensions";

    private FabricAsmEnums() {}

    public static byte[] fit(String entry, byte[] data) {
        if (!entry.equals(EXTENDER + ".class")) return data;
        ClassNode node = new ClassNode();
        new ClassReader(data).accept(node, 0);
        boolean changed = false;
        for (MethodNode m : node.methods) {
            Type[] args = Type.getArgumentTypes(m.desc);
            if ((m.access & Opcodes.ACC_STATIC) == 0 || !m.desc.endsWith(")V") || m.instructions.size() == 0) continue;
            int adder = -1, target = -1;
            for (int i = 0, slot = 0; i < args.length; slot += args[i++].getSize()) {
                if (args[i].getSort() != Type.OBJECT) continue;
                if (args[i].getInternalName().equals(ADDER)) adder = slot;
                if (args[i].getInternalName().equals(NODE)) target = slot;
            }
            if (adder < 0 || target < 0) continue;
            LabelNode go = new LabelNode();
            InsnList ask = new InsnList();
            ask.add(new VarInsnNode(Opcodes.ALOAD, target));
            ask.add(new VarInsnNode(Opcodes.ALOAD, adder));
            ask.add(new FieldInsnNode(Opcodes.GETFIELD, ADDER, "parameterTypes", "[Lorg/objectweb/asm/Type;"));
            ask.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "fit", "(L" + NODE + ";[Lorg/objectweb/asm/Type;)Z", false));
            ask.add(new JumpInsnNode(Opcodes.IFNE, go));
            ask.add(new InsnNode(Opcodes.RETURN));
            ask.add(go);
            ask.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            // two frames may not share a place
            ask.add(new InsnNode(Opcodes.NOP));
            m.instructions.insert(ask);
            m.maxStack = Math.max(m.maxStack, 2);
            changed = true;
        }
        if (!changed) return data;
        ClassWriter w = new ClassWriter(0);
        node.accept(w);
        return w.toByteArray();
    }
}
