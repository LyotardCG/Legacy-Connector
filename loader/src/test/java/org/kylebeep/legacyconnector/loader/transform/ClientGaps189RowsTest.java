package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.ForwardRenames;
import org.kylebeep.legacyconnector.loader.mapping.McpMappings;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Client members of 1.8.9 that reach the 1.12.2 shim by a row of forward/1.8.9. */
class ClientGaps189RowsTest {
    private static final String S = "legacyconnector/v1_12_2/", NC = S + "net/minecraft/client/";
    private static final String HELPERS = "org/kylebeep/legacyconnector/v1_8_9/bridge/ClientGaps189.";
    private static final LegacyVersion V = LegacyVersion.V1_8_9;

    private static String call(AbstractInsnNode insn) {
        ClassNode node = new ClassNode();
        node.name = "my/Mod";
        node.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "run", "()V", null, null);
        m.instructions.add(insn);
        node.methods.add(m);
        ForwardCalls.apply(node, new Hierarchy(ShimIndex.empty(), null, Map.of(), V), V);
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            if (i instanceof MethodInsnNode c) out.add(c.getOpcode() + " " + c.owner + "." + c.name + c.desc);
            else if (i instanceof FieldInsnNode f) out.add(f.getOpcode() + " " + f.owner + "." + f.name + ":" + f.desc);
        }
        assertEquals(1, out.size(), out::toString);
        return out.get(0);
    }

    @Test
    void theQueueOfChunksAndTheListOfEmitters() {
        String dispatcher = NC + "renderer/chunk/ChunkRenderDispatcher", queue = "Ljava/util/concurrent/BlockingQueue;", particles = NC + "particle/ParticleManager";
        assertEquals("184 " + HELPERS + "chunkQueue(L" + dispatcher + ";)" + queue, call(new FieldInsnNode(Opcodes.GETFIELD, dispatcher, "queueChunkUpdates", queue)));
        assertEquals("184 " + HELPERS + "setChunkQueue(L" + dispatcher + ";" + queue + ")V",
                call(new FieldInsnNode(Opcodes.PUTFIELD, dispatcher, "queueChunkUpdates", queue)));
        assertEquals("184 " + HELPERS + "particleEmitters(L" + particles + ";)Ljava/util/List;",
                call(new FieldInsnNode(Opcodes.GETFIELD, particles, "particleEmitters", "Ljava/util/List;")));
    }

    @Test
    void particlesSpawnWithinSixteenBlocks() {
        String renderer = NC + "renderer/RenderGlobal", particle = "L" + NC + "particle/Particle;";
        assertEquals("184 " + HELPERS + "spawnParticle(L" + renderer + ";IZDDDDDD[I)" + particle,
                call(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, renderer, "spawnParticle0", "(IZDDDDDD[I)" + particle, false)));
    }

    /** 1.8's flag took the value, 1.12.2's method of the name always asks for an update. */
    @Test
    void aChunksUpdateFlagIsSetAndCleared() {
        String chunk = NC + "renderer/chunk/RenderChunk";
        assertEquals("184 " + HELPERS + "setNeedsUpdate(L" + chunk + ";Z)V", call(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, chunk, "setNeedsUpdate", "(Z)V", false)));
    }

    /** Forge's loader was a field, and an enum constant later. */
    @Test
    void theLoaderOfBlitzModels() {
        String loader = S + "net/minecraftforge/client/model/b3d/B3DLoader";
        assertEquals("178 " + loader + ".INSTANCE:L" + loader + ";", call(new FieldInsnNode(Opcodes.GETSTATIC, loader, "instance", "L" + loader + ";")));
    }

    @Test
    void theReaderOfAVariantGoesWithItsVariant() {
        LegacyRemapper r = new LegacyRemapper(LegacyVersion.V1_12_2, McpMappings.forVersion(V), new ShimIndex(Map.of()), null);
        r.sourceRenames(ForwardRenames.forVersion(V));
        String model = "net/minecraft/client/renderer/block/model/";
        assertEquals(S + model + "Variant$Deserializer", r.map(model + "ModelBlockDefinition$Variant$Deserializer"));
        assertEquals(S + model + "ModelBlockDefinition$Deserializer", r.map(model + "ModelBlockDefinition$Deserializer"));
    }
}
