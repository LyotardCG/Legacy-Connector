package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A 1.16.5 mod's own chunk class implementing {@code IChunk} ({@code ChunkAccess}, an abstract class since 1.17), mostly a wrapper of another
 * chunk: it extends the layer's forwarding adapter, given the chunk it wraps.
 */
class ChunkAdopt1165Test implements Opcodes {
    private static final String CHUNK = "net/minecraft/world/level/chunk/ChunkAccess";
    private static final String ADAPTER = "org/kylepitcock/legacyconnector/v1_16_5/world/ChunkDelegate1165";

    private static ClassNode delegate(String desc) {
        ClassNode node = new ClassNode();
        node.version = V1_8;
        node.access = ACC_PUBLIC;
        node.name = "mod/ChunkDelegate";
        node.superName = "java/lang/Object";
        node.interfaces = new ArrayList<>(List.of(CHUNK));
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", desc, null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new VarInsnNode(ALOAD, 3));
        init.instructions.add(new FieldInsnNode(PUTFIELD, node.name, "delegate", "L" + CHUNK + ";"));
        init.instructions.add(new InsnNode(RETURN));
        node.methods.add(init);
        return node;
    }

    private static MethodInsnNode superCall(ClassNode node) {
        for (AbstractInsnNode in = node.methods.get(0).instructions.getFirst(); in != null; in = in.getNext())
            if (in instanceof MethodInsnNode call && call.name.equals("<init>")) return call;
        throw new AssertionError("no super call");
    }

    @Test
    void aWrapperOfAChunkExtendsTheAdapterWithTheChunkItWraps() {
        assertEquals(ADAPTER, StageInterfaces.adaptersOf("1.16.5").get(CHUNK));
        ClassNode node = delegate("(JL" + CHUNK + ";)V");   // (long, ChunkAccess): the chunk is in slot 3
        StageInterfaces.apply(node, "1.16.5");
        assertEquals(ADAPTER, node.superName);
        assertFalse(node.interfaces.contains(CHUNK));
        MethodInsnNode call = superCall(node);
        assertEquals(ADAPTER, call.owner);
        assertEquals("(L" + CHUNK + ";)V", call.desc);
        assertEquals(3, ((VarInsnNode) call.getPrevious()).var);
    }

    @Test
    void aChunkClassThatTakesNoChunkCallsTheAdaptersOwnConstructor() {
        ClassNode node = delegate("()V");
        StageInterfaces.apply(node, "1.16.5");
        MethodInsnNode call = superCall(node);
        assertEquals(ADAPTER, call.owner);
        assertEquals("()V", call.desc);
    }
}
