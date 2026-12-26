package org.kylebeep.legacyconnector.loader.transform;

import java.util.Map;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Forward stage A0 (1.15.2): Minecraft 1.15 asked the block whether a state conducts redstone, suffocates or lets a mob spawn, how bright and how hard it
 * is, whether it is drawn at full brightness and worked on after its chunk's features; 1.16 made these properties given to the constructor and never calls the block's methods, so a mod's overrides were silently ignored (a glowing block
 * stayed dark; 1.14 named suffocation {@code isViewBlocking}, which mc-overrides.tsv renames after this pass). A block class of the jar that declares one gets a call of {@code Blocks1152.overrides(this)} at the end of each constructor, which points
 * the block's states at the overrides.
 */
final class BlockOverrides1152Pass {
    private BlockOverrides1152Pass() {}

    static final String BLOCK = "net/minecraft/world/level/block/Block";
    static final String HELPER = "org/kylebeep/legacyconnector/v1_15_2/migrate/Blocks1152";
    private static final String STATE = "Lnet/minecraft/world/level/block/state/BlockState;";
    private static final String AT = "(" + STATE + "Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;";
    private static final Map<String, String> HOOKS = Map.of("isRedstoneConductor", AT + ")Z", "isSuffocating", AT + ")Z", "isViewBlocking", AT + ")Z",
            "isValidSpawn", AT + "Lnet/minecraft/world/entity/EntityType;)Z", "getLightEmission", "(" + STATE + ")I", "getDestroySpeed", AT + ")F",
            "emissiveRendering", "(" + STATE + ")Z", "hasPostProcess", AT + ")Z");

    static int apply(ClassNode node, Mc1201Hierarchy h) {
        if ((node.access & Opcodes.ACC_INTERFACE) != 0) return 0;
        boolean declares = false;
        for (MethodNode m : node.methods) {
            if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) == 0 && (m.desc.equals(HOOKS.get(m.name)) || m.name.equals("getMaterial") && m.desc.startsWith("(" + STATE + ")L"))) declares = true;
        }
        if (!declares || !h.isSubclassOf(node.name, BLOCK)) return 0;
        int n = 0;
        for (MethodNode m : node.methods) {
            if (!m.name.equals("<init>")) continue;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (in.getOpcode() != Opcodes.RETURN) continue;
                InsnList il = new InsnList();
                il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "overrides", "(Ljava/lang/Object;)V", false));
                m.instructions.insertBefore(in, il);
                m.maxStack = Math.max(m.maxStack, 1);
                n++;
            }
        }
        return n;
    }
}
