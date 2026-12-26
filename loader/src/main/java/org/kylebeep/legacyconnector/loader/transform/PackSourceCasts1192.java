package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * 1.16-1.19.2's {@code RepositorySource} is the layer's {@code RepositorySource1192}, but the set of a pack repository holds the game's own sources: a mod
 * that walks the set casts each to the old type. The cast goes through {@code Packs1192.asLegacySource}: a source of the old shape passes, one of the game's is
 * seen in it, anything else throws ClassCastException as the cast did. One reference in, one out.
 */
final class PackSourceCasts1192 {
    static final String SOURCE = "org/kylebeep/legacyconnector/v1_19_2/migrate/RepositorySource1192";

    private PackSourceCasts1192() {}

    static int apply(ClassNode node) {
        int count = 0;
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn.getOpcode() != Opcodes.CHECKCAST || !((TypeInsnNode) insn).desc.equals(SOURCE)) continue;
                method.instructions.set(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, "org/kylebeep/legacyconnector/v1_19_2/migrate/Packs1192", "asLegacySource",
                        "(Ljava/lang/Object;)L" + SOURCE + ";", false));
                count++;
            }
        }
        return count;
    }
}
