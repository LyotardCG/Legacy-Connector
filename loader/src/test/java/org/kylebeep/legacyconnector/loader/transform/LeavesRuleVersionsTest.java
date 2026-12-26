package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** {@code Block.canBeReplacedByLeaves}: jars up to 1.9.4 keep Forge's older rule, jars of 1.10.2 to 1.12.2 ask the 1.12.2 shim. */
class LeavesRuleVersionsTest implements Opcodes {
    private static final String S = "legacyconnector/v1_12_2/net/minecraft/";
    private static final String OLD = "(L" + S + "world/IBlockAccess;L" + S + "util/math/BlockPos;)Z";
    private static final String NEW = "(L" + S + "block/state/IBlockState;L" + S + "world/IBlockAccess;L" + S + "util/math/BlockPos;)Z";

    private static String call(LegacyVersion version, int opcode, String desc) {
        ClassNode node = new ClassNode();
        node.name = "mod/Tree";
        node.superName = S + "block/Block";
        MethodNode m = new MethodNode(ACC_PUBLIC, "run", "()V", null, null);
        MethodInsnNode call = new MethodInsnNode(opcode, S + "block/Block", "canBeReplacedByLeaves", desc, false);
        m.instructions.add(call);
        node.methods.add(m);
        ForwardRedirects.apply(node, version);
        return call.owner.substring(call.owner.lastIndexOf('/') + 1) + "." + call.name;
    }

    @Test
    void eachVersionKeepsItsRule() {
        assertEquals("Redirects189.canBeReplacedByLeaves", call(LegacyVersion.V1_8_9, INVOKEVIRTUAL, OLD));
        assertEquals("Redirects189.superCanBeReplacedByLeaves", call(LegacyVersion.V1_8_9, INVOKESPECIAL, OLD));
        assertEquals("Redirects194.canBeReplacedByLeaves", call(LegacyVersion.V1_9_4, INVOKEVIRTUAL, NEW));
        assertEquals("Redirects194.superCanBeReplacedByLeaves", call(LegacyVersion.V1_9_4, INVOKESPECIAL, NEW));
        assertEquals("Block.canBeReplacedByLeaves", call(LegacyVersion.V1_10_2, INVOKEVIRTUAL, NEW));
        assertEquals("Block.canBeReplacedByLeaves", call(LegacyVersion.V1_11_2, INVOKEVIRTUAL, NEW));
    }
}
