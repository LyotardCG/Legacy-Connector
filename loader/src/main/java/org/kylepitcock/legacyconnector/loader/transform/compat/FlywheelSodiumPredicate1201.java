package org.kylepitcock.legacyconnector.loader.transform.compat;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * MOD COMPAT (Flywheel 1.0 for Forge 1.20.1, mod id "flywheel", nested in Create 6): its Sodium block entity render predicate answers
 * {@code VisualizationHelper.tryAddBlockEntity(be)}, true when Flywheel took the block entity over. Sodium's predicate answers whether the block entity is
 * drawn by its renderer, so Sodium dropped every block entity Flywheel did not take (all of them while Flywheel is off, under a shader pack): Create's
 * kinetic parts were invisible. On Forge 1.20.1 that code never ran (no Sodium there); Flywheel's own 1.21.1 build answers
 * {@code !tryAddBlockEntity(be)}, which this makes of it. Matched by class, method and exact body; anything else is left alone.
 */
public final class FlywheelSodiumPredicate1201 implements Opcodes {
    private static final String OWNER = "dev/engine_room/flywheel/impl/compat/SodiumCompat$Internals";
    private static final String HELPER = "dev/engine_room/flywheel/lib/visualization/VisualizationHelper";
    private static final String DESC = "(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;)Z";

    private FlywheelSodiumPredicate1201() {}

    /** @return 1 when the predicate was turned around */
    public static int apply(ClassNode node, java.util.List<String> notes) {
        if (!OWNER.equals(node.name)) return 0;
        for (MethodNode m : node.methods) {
            if (!m.name.startsWith("lambda$") || !DESC.equals(m.desc) || (m.access & ACC_STATIC) == 0) continue;
            AbstractInsnNode[] code = real(m.instructions);
            if (code.length != 3 || !(code[0] instanceof VarInsnNode load) || load.getOpcode() != ALOAD || load.var != 2
                    || !(code[1] instanceof MethodInsnNode call) || call.getOpcode() != INVOKESTATIC || !HELPER.equals(call.owner)
                    || !"tryAddBlockEntity".equals(call.name) || !"(Lnet/minecraft/world/level/block/entity/BlockEntity;)Z".equals(call.desc)
                    || code[2].getOpcode() != IRETURN) continue;
            LabelNode taken = new LabelNode();
            InsnList not = new InsnList();
            not.add(new JumpInsnNode(IFNE, taken));
            not.add(new InsnNode(ICONST_1));
            not.add(new InsnNode(IRETURN));
            not.add(taken);
            not.add(new InsnNode(ICONST_0));
            m.instructions.insertBefore(code[2], not);
            notes.add("Flywheel's Sodium block entity predicate answers whether the block entity is drawn by its renderer (as Flywheel's 1.21.1 build does)");
            return 1;
        }
        return 0;
    }

    private static AbstractInsnNode[] real(InsnList list) {
        java.util.List<AbstractInsnNode> out = new java.util.ArrayList<>();
        for (AbstractInsnNode n : list) if (n.getOpcode() >= 0) out.add(n);
        return out.toArray(new AbstractInsnNode[0]);
    }
}
