package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A 1.16/1.17 client hook of ClientPacketListener.handleLevelChunk: 1.18 merged the chunk and light packets and named the handler
 * handleLevelChunkWithLight. The 1.17.1 member row moves the selector, whatever descriptor the selector reaches the lookup with.
 */
class ChunkPacketRename1165Test {
    private static final String LISTENER = "net/minecraft/client/multiplayer/ClientPacketListener";
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";

    private static String selectorAfter(String source, String selector, String packet) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = "m/ChunkHookMixin";
        n.superName = "java/lang/Object";
        AnnotationNode mx = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mx.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(LISTENER)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(mx));
        MethodNode m = new MethodNode(ACC_PRIVATE, "onChunk", "(L" + packet + ";" + CI + ")V", null, null);
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 3;
        m.maxStack = 1;
        AnnotationNode inj = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "TAIL"));
        inj.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector)), "at", new ArrayList<Object>(List.of(at))));
        m.invisibleAnnotations = new ArrayList<>(List.of(inj));
        n.methods.add(m);
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource(source), st);
        assertTrue(st.dropped.isEmpty(), st.dropped + " " + st.repair.notes);
        @SuppressWarnings("unchecked")
        List<Object> method = (List<Object>) n.methods.get(0).invisibleAnnotations.get(0).values.get(1);
        return (String) method.get(0);
    }

    @Test
    void theHookMovesToTheMergedPacketsHandler() {
        String merged = "net/minecraft/network/protocol/game/ClientboundLevelChunkWithLightPacket";
        for (String source : List.of("1.16.5", "1.17.1")) {
            String s = selectorAfter(source, "handleLevelChunk(L" + merged + ";)V", merged);
            assertTrue(s.startsWith("handleLevelChunkWithLight"), source + ": " + s);
            assertEquals("handleLevelChunkWithLight", selectorAfter(source, "handleLevelChunk", merged), source);
        }
    }
}
