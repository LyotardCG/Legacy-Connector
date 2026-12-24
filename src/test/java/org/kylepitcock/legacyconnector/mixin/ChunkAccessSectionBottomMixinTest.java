package org.kylepitcock.legacyconnector.mixin;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The section-bottom hook runs at the end of {@code ChunkAccess}'s constructor, where {@code ImposterProtoChunk} has not yet set the chunk it
 * wraps (it assigns it after {@code super(...)}): a call of the virtual {@code getSections()} there threw at every chunk's FULL step and stopped
 * world creation. The hook reads the constructor's own {@code sections} field and calls no method {@code ImposterProtoChunk} overrides (each of
 * those reads the wrapped chunk).
 */
class ChunkAccessSectionBottomMixinTest {
    @Test
    void theHookReadsTheFieldNotTheVirtualGetter() throws Exception {
        ClassNode node = new ClassNode();
        try (InputStream in = ChunkAccessSectionBottomMixinTest.class.getResourceAsStream("ChunkAccessSectionBottomMixin.class")) {
            new ClassReader(in).accept(node, 0);
        }
        java.util.Set<String> overridden = new java.util.HashSet<>();
        for (java.lang.reflect.Method m : net.minecraft.world.level.chunk.ImposterProtoChunk.class.getDeclaredMethods()) overridden.add(m.getName());
        assertTrue(overridden.contains("getSections"), "ImposterProtoChunk still overrides getSections");
        boolean readsField = false;
        for (MethodNode m : node.methods) {
            if (!m.name.equals("legacyconnector$sectionBottoms")) continue;
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof MethodInsnNode call && call.getOpcode() != Opcodes.INVOKESTATIC)
                    assertFalse(overridden.contains(call.name), "the hook calls " + call.name + ", which ImposterProtoChunk answers from its unset wrapped chunk");
                if (insn instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETFIELD && f.name.equals("sections")) readsField = true;
            }
        }
        assertTrue(readsField, "the hook reads ChunkAccess.sections");
    }
}
