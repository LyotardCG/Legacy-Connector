package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.ForwardRenames;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Id fields and a constructor of 1.4.7 to 1.6.4 that the member tables send to helpers. */
class OldFieldRules164Test {
    private static final String P = "legacyconnector/v1_7_10/";

    private static String last(LegacyVersion version, AbstractInsnNode... insns) {
        ClassNode node = new ClassNode();
        node.name = "my/Mod";
        node.superName = P + "net/minecraft/world/WorldServer";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        for (AbstractInsnNode i : insns) m.instructions.add(i);
        node.methods.add(m);
        assertEquals(1, ForwardCalls.apply(node, new Hierarchy(ShimIndex.empty(), null, Map.of(), version), version));
        MethodInsnNode call = (MethodInsnNode) m.instructions.getLast();
        return call.getOpcode() + " " + call.owner + "." + call.name + call.desc.replace(P, "");
    }

    private static FieldInsnNode field(int opcode, String owner, String name) {
        return new FieldInsnNode(opcode, P + owner, name, "I");
    }

    @Test
    void theBlockAnArrowSticksIn() {
        String helper = "184 legacyconnector/v1_6_4/forward/Forward164.", arrow = "net/minecraft/entity/projectile/EntityArrow";
        assertEquals(helper + "arrowInTile(L" + arrow + ";)I", last(LegacyVersion.V1_6_4, field(Opcodes.GETFIELD, arrow, "inTile")));
        assertEquals(helper + "setArrowInTile(L" + arrow + ";I)V", last(LegacyVersion.V1_6_4, field(Opcodes.PUTFIELD, arrow, "inTile")));
    }

    @Test
    void theCropOfSeedsInEveryIdVersion() {
        for (LegacyVersion v : new LegacyVersion[] {LegacyVersion.V1_4_7, LegacyVersion.V1_5_2, LegacyVersion.V1_6_4}) {
            assertEquals("184 legacyconnector/v1_6_4/forward/Forward164.seedsBlockType(Lnet/minecraft/item/ItemSeeds;)I",
                    last(v, field(Opcodes.GETFIELD, "net/minecraft/item/ItemSeeds", "blockType")));
        }
    }

    @Test
    void theIconIndexOfAnEmptySlot() {
        String helper = "184 org/kylebeep/legacyconnector/v1_6_4/bridge/Redirects147.", slot = "net/minecraft/inventory/Slot";
        assertEquals(helper + "slotBackgroundIconIndex(L" + slot + ";)I", last(LegacyVersion.V1_4_7, field(Opcodes.GETFIELD, slot, "backgroundIconIndex")));
        assertEquals(helper + "setSlotBackgroundIconIndex(L" + slot + ";I)V", last(LegacyVersion.V1_4_7, field(Opcodes.PUTFIELD, slot, "backgroundIconIndex")));
    }

    /** A proxy of a server world hands on the provider; the log agent has no place any more. */
    @Test
    void aServerWorldOverAGivenProvider() {
        String kept = "Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/world/storage/ISaveHandler;Ljava/lang/String;Lnet/minecraft/world/WorldProvider;"
                + "Lnet/minecraft/world/WorldSettings;Lnet/minecraft/profiler/Profiler;";
        AbstractInsnNode[] code = new AbstractInsnNode[9];
        for (int i = 0; i < 8; i++) code[i] = new VarInsnNode(Opcodes.ALOAD, i == 0 ? 0 : 1);
        code[8] = new MethodInsnNode(Opcodes.INVOKESPECIAL, P + "net/minecraft/world/WorldServer", "<init>",
                "(" + (kept + "Lnet/minecraft/logging/ILogAgent;").replace("net/minecraft/", P + "net/minecraft/") + ")V", false);
        assertEquals("183 " + P + "net/minecraft/world/WorldServer.<init>(" + kept + ")V", last(LegacyVersion.V1_6_4, code));
    }

    @Test
    void librariesClassesThatMoved() {
        assertEquals("codechicken/lib/asm/ASMBlock", ForwardRenames.map(LegacyVersion.V1_6_4, "codechicken/lib/asm/ASMReader$ASMBlock"));
        assertEquals("forestry/api/apiculture/IBeeRoot", ForwardRenames.map(LegacyVersion.V1_4_7, "forestry/api/apiculture/IBreedingManager"));
    }
}
