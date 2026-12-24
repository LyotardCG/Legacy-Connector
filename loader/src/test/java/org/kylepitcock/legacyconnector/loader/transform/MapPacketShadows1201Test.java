package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A mixin's shadows of the 1.20.1 map packet fields (int map id, List decorations, colour patch) read the 1.21.1 record. */
class MapPacketShadows1201Test {
    private static final String PACKET = "net/minecraft/network/protocol/game/ClientboundMapItemDataPacket";

    @Test
    void shadowReadsGoToTheRecordHelpers() {
        Mc1201Tables t = Mc1201Tables.forSource("1.20.1");
        String[][] fields = {{"mapId", "I", "mapPacketId"}, {"decorations", "Ljava/util/List;", "mapPacketDecorations"},
                {"colorPatch", "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData$MapPatch;", "mapPacketColorPatch"}};
        for (String[] f : fields) {
            ClassNode node = new ClassNode();
            node.name = "mod/MapPacketMixin";
            FieldNode shadow = new FieldNode(Opcodes.ACC_PRIVATE, f[0], f[1], null, null);
            node.fields.add(shadow);
            MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, "read", "()V", null, null);
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, node.name, f[0], f[1]));
            m.instructions.add(new InsnNode(f[1].equals("I") ? Opcodes.POP : Opcodes.POP));
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            node.methods.add(m);
            assertTrue(Mixin1201.rerouteShadowedField(node, shadow, PACKET, t), f[0]);
            List<String> calls = new ArrayList<>();
            for (var in : m.instructions) if (in instanceof MethodInsnNode mi) calls.add(mi.name);
            assertEquals(List.of(f[2]), calls, f[0]);
        }
    }
}
