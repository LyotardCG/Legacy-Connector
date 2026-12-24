package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** The 1.20.1 map data packet's work points, fields and map renderer update (a record with a codec, MapId, Optionals since 1.20.5). */
class MapPacket1201RowsTest {
    private static final String PACKET = "net/minecraft/network/protocol/game/ClientboundMapItemDataPacket";
    private static final String PATCH = "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData$MapPatch;";

    @Test
    void theBufferConstructorIsTheLayersReadPoint() {
        assertEquals("lc$read", TargetRemap.movedConstructor(PACKET, "(Lnet/minecraft/network/FriendlyByteBuf;)V"));
    }

    @Test
    void theServersConstructorTakesAMapId() {
        TargetRemap.Entry e = TargetRemap.method(PACKET, "<init>", "(IBZLjava/util/Collection;" + PATCH + ")V");
        assertNotNull(e);
        assertEquals("(Lnet/minecraft/world/level/saveddata/maps/MapId;BZLjava/util/Collection;" + PATCH + ")V", e.newDesc());
        assertEquals("MixinTargetCompat.mapIdInt@0", e.argMap().get(0));
    }

    @Test
    void wrapOperationOfTheMapUpdateTakesTheMapIdAndPassesThePacketOn() {
        String old = "(ILnet/minecraft/world/level/saveddata/maps/MapItemSavedData;)V";
        String renderer = "net/minecraft/client/gui/MapRenderer";
        CallShape1201.Row row = TargetRemap.callShape(renderer, "update", old);
        assertNotNull(row);
        ClassNode node = new ClassNode();
        node.name = "mod/ClientPacketListenerMixin";
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, "extraData", "(L" + renderer + ";ILnet/minecraft/world/level/saveddata/maps/MapItemSavedData;"
                + "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;L" + PACKET + ";)V", null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", "L" + renderer + ";update" + old));
        AnnotationNode wrap = new AnnotationNode(CallShape1201.WRAP_OPERATION);
        wrap.values = new ArrayList<>(List.of("method", List.of("handleMapItemData"), "at", at));
        h.visibleAnnotations = new ArrayList<>(List.of(wrap));
        node.methods.add(h);
        assertTrue(CallShape1201.wrap(node, h, wrap, renderer, old, row));
        MethodNode w = node.methods.get(1);
        assertEquals("(L" + renderer + ";Lnet/minecraft/world/level/saveddata/maps/MapId;Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;"
                + "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;L" + PACKET + ";)V", w.desc);
        List<String> calls = new ArrayList<>();
        for (var in : w.instructions) if (in instanceof MethodInsnNode mi) calls.add(mi.name);
        assertEquals(List.of("mapIdInt", "mapUpdate", "extraData"), calls);
    }
}
