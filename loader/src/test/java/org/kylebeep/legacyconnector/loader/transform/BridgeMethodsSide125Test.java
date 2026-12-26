package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Forge 1.0 to 1.2.5's {@code Block.isBlockSolidOnSide(world, x, y, z, side)}: a mod's override answers isSideSolid, its super call reaches the shim's. */
class BridgeMethodsSide125Test implements Opcodes {
    private static final String P = "legacyconnector/v1_7_10/net/minecraft/";
    private static final String BLOCK = P + "block/Block", WORLD = P + "world/World", ACCESS = P + "world/IBlockAccess";
    private static final String DIRECTION = "legacyconnector/v1_7_10/net/minecraftforge/common/util/ForgeDirection";
    private static final String OLD = "(L" + WORLD + ";IIII)Z", NEW = "(L" + ACCESS + ";IIIL" + DIRECTION + ";)Z";

    @Test
    void theNumberedSideIsBridgedBothWays() {
        Map<String, ClassInfo> shim = new HashMap<>();
        for (String c : List.of(BLOCK, WORLD, DIRECTION)) shim.put(c, new ClassInfo(c, "java/lang/Object", List.of(), ACC_PUBLIC));
        shim.put(ACCESS, new ClassInfo(ACCESS, "java/lang/Object", List.of(), ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT));
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
        Hierarchy h = new Hierarchy(new ShimIndex(shim), null, Map.of(), LegacyVersion.V1_4_7);
        ClassNode n = new ClassNode();
        n.version = V1_6;
        n.access = ACC_PUBLIC;
        n.name = "mod/Slab";
        n.superName = BLOCK;
        MethodNode m = new MethodNode(ACC_PUBLIC, "isBlockSolidOnSide", OLD, null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        for (int i = 2; i < 6; i++) m.instructions.add(new VarInsnNode(ILOAD, i));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, BLOCK, "isBlockSolidOnSide", OLD, false));
        m.instructions.add(new InsnNode(IRETURN));
        m.maxLocals = 6;
        m.maxStack = 6;
        n.methods.add(m);
        h.addLocal(ClassInfo.of(n));

        assertEquals(2, BridgeMethods.apply(n, h, LegacyVersion.V1_4_7));
        MethodNode bridge = n.methods.stream().filter(x -> x.name.equals("isSideSolid") && x.desc.equals(NEW)).findFirst().orElse(null);
        assertNotNull(bridge);
        List<String> asked = calls(bridge);
        assertEquals("isBlockSolidOnSide" + OLD, asked.get(asked.size() - 1));
        assertEquals("ordinal()I", asked.get(asked.size() - 2));
        assertEquals(List.of("getOrientation(I)L" + DIRECTION + ";", "isSideSolid" + NEW), calls(m));
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c) out.add(c.name + c.desc);
        return out;
    }
}
