package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;

/**
 * Slime sizing of 1.20.1 mods. 1.20.1's {@code Slime.getDimensions(pose)} was {@code super.getDimensions(pose).scale(0.255F * size)} and slime-like entity
 * types were registered with {@code sized(2.04F, 2.04F)}; 1.21.1's {@code Slime.getDefaultDimensions(pose)} scales by {@code size} alone, because the
 * vanilla types now say 0.52. A mod slime keeps its 2.04 type, so its hitbox came out about 3.9 times too big (hovering at island edges, landing particles
 * far outside the model). Direct subclasses of {@code Slime} and {@code MagmaCube} get an override applying the 0.255 factor the old method had.
 */
final class SlimeDimensions1201 {
    private static final String SLIME = "net/minecraft/world/entity/monster/Slime";
    private static final String MAGMA = "net/minecraft/world/entity/monster/MagmaCube";
    private static final String DIMS = "net/minecraft/world/entity/EntityDimensions";
    private static final String DESC = "(Lnet/minecraft/world/entity/Pose;)L" + DIMS + ";";

    private SlimeDimensions1201() {}

    /** @return 1 when the override was added */
    static int apply(ClassNode node) {
        if (!SLIME.equals(node.superName) && !MAGMA.equals(node.superName)) return 0;
        for (MethodNode m : node.methods) {
            if (m.desc.equals(DESC) && (m.name.equals("getDefaultDimensions") || m.name.equals("getDimensions"))) return 0;
        }
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "getDefaultDimensions", DESC, null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, node.superName, "getDefaultDimensions", DESC, false));
        m.instructions.add(new LdcInsnNode(0.255F));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, DIMS, "scale", "(F)L" + DIMS + ";", false));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = 3;
        m.maxLocals = 2;
        node.methods.add(m);
        return 1;
    }
}
