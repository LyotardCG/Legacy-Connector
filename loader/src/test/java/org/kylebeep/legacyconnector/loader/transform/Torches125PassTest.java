package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Only the block writes that carry metadata change their owner; name and descriptor stay. */
class Torches125PassTest {
    @Test
    void writesWithMetadataGoToTheTorchHelper() {
        ClassNode node = new ClassNode();
        node.name = "mod_Example";
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "build", "()V", null, null);
        String[][] calls = {{Torches125Pass.WORLD, "setBlockAndMetadataWithNotify"}, {Torches125Pass.WORLD, "setBlockAndMetadata"},
                {Torches125Pass.WORLD, "setBlockAndMetadataWithUpdate"}, {Torches125Pass.CHUNK, "setBlockIDWithMetadata"},
                {Torches125Pass.WORLD, "setBlockWithNotify"}, {Torches125Pass.WORLD, "setBlockMetadataWithNotify"}, {Torches125Pass.CHUNK, "getBlockID"},
                {"mod_Example", "setBlockAndMetadata"}};
        for (String[] c : calls) method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, c[0], c[1], "(IIIII)Z", false));
        node.methods.add(method);

        assertEquals(4, Torches125Pass.apply(node));
        List<String> owners = new ArrayList<>();
        for (AbstractInsnNode insn : method.instructions) {
            MethodInsnNode m = (MethodInsnNode) insn;
            assertEquals("(IIIII)Z", m.desc);
            owners.add(m.owner);
        }
        String h = Torches125Pass.HELPER, w = Torches125Pass.WORLD, c = Torches125Pass.CHUNK;
        assertEquals(List.of(h, h, h, h, w, w, c, "mod_Example"), owners);
        assertEquals(0, Torches125Pass.apply(node), "a second pass finds nothing");
    }
}
