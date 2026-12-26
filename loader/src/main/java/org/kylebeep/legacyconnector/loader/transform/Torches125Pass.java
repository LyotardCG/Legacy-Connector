package org.kylebeep.legacyconnector.loader.transform;

import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Minecraft 1.2.5 and 1.3.2 jars only: their block writes with metadata go to {@code Torches125}, because torches picked a wall on every placement then. Runs after
 * {@link ShimLinker}, when the calls have the static 1.4.7 and id facade forms.
 */
public final class Torches125Pass {
    private Torches125Pass() {}

    static final String WORLD = "org/kylebeep/legacyconnector/v1_6_4/bridge/Redirects147";
    static final String CHUNK = "legacyconnector/v1_6_4/facade/net/minecraft/world/chunk/Chunk";
    static final String HELPER = "org/kylebeep/legacyconnector/v1_6_4/bridge/Torches125";
    private static final Set<String> WORLD_WRITES = Set.of("setBlockAndMetadataWithNotify", "setBlockAndMetadata", "setBlockAndMetadataWithUpdate");

    /** @return the number of call sites rewritten */
    public static int apply(ClassNode node) {
        int n = 0;
        for (MethodNode method : node.methods) {
            if (method.instructions == null) continue;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode m) || m.getOpcode() != Opcodes.INVOKESTATIC) continue;
                if (!(m.owner.equals(WORLD) && WORLD_WRITES.contains(m.name) || m.owner.equals(CHUNK) && m.name.equals("setBlockIDWithMetadata"))) continue;
                m.owner = HELPER;
                n++;
            }
        }
        return n;
    }
}
