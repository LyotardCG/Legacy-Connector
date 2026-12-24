package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.kylepitcock.legacyconnector.loader.shim.ClassInfo;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** {@link WorldFloorReadRewriter}: a read of 1.7.10's bedrock layer by its literal height ({@code getBlock(x, 0, z)}) reads the world's bottom. */
class WorldFloorReadRewriterTest implements Opcodes {
    private static final String P = "legacyconnector/v1_7_10/";
    private static final String WORLD = P + "net/minecraft/world/World";
    private static final String ACCESS = P + "net/minecraft/world/IBlockAccess";
    private static final String BLOCK = P + "net/minecraft/block/Block";
    private static final String GET = "(III)L" + BLOCK + ";";

    private static Hierarchy hierarchy() {
        Map<String, ClassInfo> shim = new HashMap<>();
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
        shim.put(ACCESS, new ClassInfo(ACCESS, "java/lang/Object", List.of(), ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT));
        shim.put(WORLD, new ClassInfo(WORLD, "java/lang/Object", List.of(ACCESS), ACC_PUBLIC | ACC_ABSTRACT));
        shim.put(BLOCK, new ClassInfo(BLOCK, "java/lang/Object", List.of(), ACC_PUBLIC));
        return new Hierarchy(new ShimIndex(shim), null, Map.of(), LegacyVersion.V1_7_10);
    }

    /** {@code static void test(World w, int x, int y, int z)} whose body reads {@code owner.name(x, <y>, z)} once and drops the result. */
    private static ClassNode reading(String owner, String name, String desc, int yInsn, int invoke) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "mod/Explosion";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "test", "(L" + owner + ";III)V", null, null);
        m.visitVarInsn(ALOAD, 0);
        m.visitVarInsn(ILOAD, 1);
        if (yInsn == ILOAD) m.visitVarInsn(ILOAD, 2);
        else m.visitInsn(yInsn);
        m.visitVarInsn(ILOAD, 3);
        m.visitMethodInsn(invoke, owner, name, desc, invoke == INVOKEINTERFACE);
        m.visitInsn(POP);
        m.visitInsn(RETURN);
        m.maxStack = 4;
        m.maxLocals = 4;
        n.methods.add(m);
        return n;
    }

    /** {@code int y = 0; [y++;] world.getBlock(x, y, z);} */
    private static ClassNode readingLocal(boolean changed) {
        ClassNode n = reading(WORLD, "getBlock", GET, ICONST_0, INVOKEVIRTUAL);
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "test", "(L" + WORLD + ";III)V", null, null);
        m.visitInsn(ICONST_0);
        m.visitVarInsn(ISTORE, 4);
        if (changed) m.visitIincInsn(4, 1);
        m.visitVarInsn(ALOAD, 0);
        m.visitVarInsn(ILOAD, 1);
        m.visitVarInsn(ILOAD, 4);
        m.visitVarInsn(ILOAD, 3);
        m.visitMethodInsn(INVOKEVIRTUAL, WORLD, "getBlock", GET, false);
        m.visitInsn(POP);
        m.visitInsn(RETURN);
        m.maxStack = 4;
        m.maxLocals = 5;
        n.methods.set(0, m);
        return n;
    }

    private static List<String> calls(ClassNode n) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i : n.methods.get(0).instructions) {
            if (i instanceof MethodInsnNode c) out.add(c.owner.substring(c.owner.lastIndexOf('/') + 1) + "." + c.name + c.desc);
        }
        return out;
    }

    @Test
    void aReadOfTheLiteralFloorReadsTheWorldsBottom() {
        ClassNode n = reading(WORLD, "getBlock", GET, ICONST_0, INVOKEVIRTUAL);
        assertEquals(1, WorldFloorReadRewriter.apply(n, hierarchy(), LegacyVersion.V1_7_10));
        assertEquals(List.of("BuildHeight.floorBlock(L" + ACCESS + ";III)L" + BLOCK + ";"), calls(n));

        ClassNode meta = reading(ACCESS, "getBlockMetadata", "(III)I", ICONST_0, INVOKEINTERFACE);
        assertEquals(1, WorldFloorReadRewriter.apply(meta, hierarchy(), LegacyVersion.V1_7_10));
        assertEquals(List.of("BuildHeight.floorMeta(L" + ACCESS + ";III)I"), calls(meta));
    }

    @Test
    void anAirCheckAndALocalHoldingZeroAreFloorReadsToo() {
        ClassNode air = reading(WORLD, "isAirBlock", "(III)Z", ICONST_0, INVOKEVIRTUAL);
        assertEquals(1, WorldFloorReadRewriter.apply(air, hierarchy(), LegacyVersion.V1_7_10));
        assertEquals(List.of("BuildHeight.floorAir(L" + ACCESS + ";III)Z"), calls(air));

        ClassNode local = readingLocal(false);
        assertEquals(1, WorldFloorReadRewriter.apply(local, hierarchy(), LegacyVersion.V1_7_10));
        assertEquals(List.of("BuildHeight.floorBlock(L" + ACCESS + ";III)L" + BLOCK + ";"), calls(local));
        assertEquals(0, WorldFloorReadRewriter.apply(readingLocal(true), hierarchy(), LegacyVersion.V1_7_10), "a counter that moved on from 0");
    }

    @Test
    void otherHeightsOwnersAndVersionsAreLeftAlone() {
        Hierarchy h = hierarchy();
        assertEquals(0, WorldFloorReadRewriter.apply(reading(WORLD, "getBlock", GET, ILOAD, INVOKEVIRTUAL), h, LegacyVersion.V1_7_10), "a variable y");
        assertEquals(0, WorldFloorReadRewriter.apply(reading(WORLD, "getBlock", GET, ICONST_1, INVOKEVIRTUAL), h, LegacyVersion.V1_7_10), "y = 1");
        assertEquals(0, WorldFloorReadRewriter.apply(reading("mod/Grid", "getBlock", GET, ICONST_0, INVOKEVIRTUAL), h, LegacyVersion.V1_7_10), "not a world");
        assertEquals(0, WorldFloorReadRewriter.apply(reading(WORLD, "getBlock", GET, ICONST_0, INVOKEVIRTUAL), h, LegacyVersion.V1_12_2), "1.12.2");
    }
}
