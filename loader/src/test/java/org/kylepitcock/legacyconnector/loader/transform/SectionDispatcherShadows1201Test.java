package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A mixin's shadow of 1.20.1 {@code ChunkRenderDispatcher.freeBufferCount} (a debug screen's free buffer count) reads 1.21.1's
 * {@code SectionRenderDispatcher.getFreeBufferCount()} instead of answering 0.
 */
class SectionDispatcherShadows1201Test {
    private static final String DISPATCHER = "net/minecraft/client/renderer/chunk/SectionRenderDispatcher";

    @Test
    void theFreeBufferCountShadowReadsThePoolCount() {
        Mc1201Tables t = Mc1201Tables.forSource("1.20.1");
        ClassNode node = new ClassNode();
        node.name = "mod/ChunkBuilderMixin";
        FieldNode shadow = new FieldNode(Opcodes.ACC_PRIVATE, "freeBufferCount", "I", null, null);
        node.fields.add(shadow);
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "getBufferCount", "()I", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, node.name, "freeBufferCount", "I"));
        m.instructions.add(new InsnNode(Opcodes.IRETURN));
        node.methods.add(m);
        assertTrue(Mixin1201.rerouteShadowedField(node, shadow, DISPATCHER, t));
        List<String> calls = new ArrayList<>();
        for (var in : m.instructions) if (in instanceof MethodInsnNode mi) calls.add(mi.owner + "." + mi.name + mi.desc);
        assertEquals(List.of("org/kylepitcock/legacyconnector/v1_20_1/migrate/Round15ClientCompat.freeBufferCount(L" + DISPATCHER + ";)I"), calls);
    }
}
