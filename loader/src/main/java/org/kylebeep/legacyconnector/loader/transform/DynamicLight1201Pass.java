package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A mod block that works out its light from the position ({@code getLightEmission(state, level, pos)}) has to say so since NeoForge:
 * a chunk being lit is searched for light sources by block state alone unless {@code hasDynamicLightEmission(state)} is true, which no
 * Forge mod declares (the method did not exist). Placed by world generation, its blocks stayed dark. A class that declares the position
 * form and not the flag gets the flag. Names are the host's: this runs after the renames.
 */
final class DynamicLight1201Pass {
    private static final String STATE = "Lnet/minecraft/world/level/block/state/BlockState;";
    static final String EMISSION_DESC = "(" + STATE + "Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)I";
    static final String FLAG = "hasDynamicLightEmission";
    static final String FLAG_DESC = "(" + STATE + ")Z";

    private DynamicLight1201Pass() {}

    static int apply(ClassNode node) {
        if ((node.access & Opcodes.ACC_INTERFACE) != 0 || isMixin(node)) return 0;
        boolean positional = false;
        for (MethodNode m : node.methods) {
            if (m.name.equals(FLAG) && m.desc.equals(FLAG_DESC)) return 0;
            positional |= m.name.equals("getLightEmission") && m.desc.equals(EMISSION_DESC)
                    && (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_ABSTRACT)) == 0;
        }
        if (!positional) return 0;
        MethodNode flag = new MethodNode(Opcodes.ACC_PUBLIC, FLAG, FLAG_DESC, null, null);
        flag.instructions.add(new InsnNode(Opcodes.ICONST_1));
        flag.instructions.add(new InsnNode(Opcodes.IRETURN));
        flag.maxStack = 1;
        flag.maxLocals = 2;
        node.methods.add(flag);
        return 1;
    }

    private static boolean isMixin(ClassNode node) {
        if (node.invisibleAnnotations == null) return false;
        return node.invisibleAnnotations.stream().anyMatch(a -> a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;"));
    }
}
