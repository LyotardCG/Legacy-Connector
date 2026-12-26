package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.ForwardMembers;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** 1.8.9 members 1.12.2 has under another name, owner or shape: the rows of forward/1.8.9, 1.9.4 and 1.10.2, on a fake shim. */
class RenamedMembers189Test implements Opcodes {
    private static final String S = "legacyconnector/v1_12_2/", M = S + "net/minecraft/";
    private static final String R = M + "client/renderer/", E = M + "entity/";
    private static final String REDIRECTS = "org/kylebeep/legacyconnector/v1_8_9/bridge/Redirects189", CLIENT = "org/kylebeep/legacyconnector/v1_8_9/bridge/Client189";
    private static final String TASKS = "org/kylebeep/legacyconnector/v1_8_9/bridge/TaskList189";

    private static String l(String cls) {
        return "L" + cls + ";";
    }

    private static Hierarchy hierarchy() {
        Map<String, ClassInfo> shim = new HashMap<>();
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
        for (String c : List.of(E + "Entity", M + "block/BlockChest", M + "block/BlockLiquid", M + "client/model/ModelBiped", R + "BlockModelRenderer", R + "entity/Render",
                R + "chunk/RenderChunk", R + "RenderGlobal", M + "world/World", M + "util/math/BlockPos", M + "util/EnumHandSide", M + "util/EnumHand", E + "ai/EntityAITasks",
                R + "ItemRenderer", M + "command/CommandHelp", M + "creativetab/CreativeTabs", M + "item/ItemStack", R + "block/model/ItemCameraTransforms",
                R + "tileentity/TileEntityRendererDispatcher", R + "BufferBuilder", R + "block/model/ItemTransformVec3f", M + "block/BlockChest$Type", M + "item/Item")) {
            shim.put(c, new ClassInfo(c, "java/lang/Object", List.of(), ACC_PUBLIC));
        }
        int itf = ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT;
        for (String c : List.of(M + "block/state/IBlockState", R + "chunk/IRenderChunkFactory", M + "world/IBlockAccess", R + "block/model/IBakedModel")) shim.put(c, new ClassInfo(c, "java/lang/Object", List.of(), itf));
        shim.put(E + "EntityLivingBase", new ClassInfo(E + "EntityLivingBase", E + "Entity", List.of(), ACC_PUBLIC));
        shim.put(E + "EntityLiving", new ClassInfo(E + "EntityLiving", E + "EntityLivingBase", List.of(), ACC_PUBLIC));
        shim.put(M + "block/BlockDynamicLiquid", new ClassInfo(M + "block/BlockDynamicLiquid", M + "block/BlockLiquid", List.of(), ACC_PUBLIC));
        return new Hierarchy(new ShimIndex(shim), null, Map.of(), LegacyVersion.V1_8_9);
    }

    private static ClassNode mod(Hierarchy h, String sup, String... interfaces) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "mod/Thing";
        n.superName = sup;
        n.interfaces.addAll(List.of(interfaces));
        h.addLocal(ClassInfo.of(n));
        return n;
    }

    private static MethodNode method(ClassNode n, String name, String desc, AbstractInsnNode... body) {
        MethodNode m = new MethodNode(ACC_PUBLIC, name, desc, null, null);
        for (AbstractInsnNode i : body) m.instructions.add(i);
        m.maxLocals = 16;
        n.methods.add(m);
        return m;
    }

    private static MethodNode find(ClassNode n, String name, String desc) {
        for (MethodNode m : n.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m;
        return null;
    }

    /** The calls and field accesses of a method, in order. */
    private static List<String> refs(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions.toArray()) {
            if (i instanceof MethodInsnNode c) out.add(c.getOpcode() + " " + c.owner + "." + c.name + c.desc);
            else if (i instanceof FieldInsnNode f) out.add(f.getOpcode() + " " + f.owner + "." + f.name);
        }
        return out;
    }

    /** The one instruction of a method after the calls and fields were rewritten. */
    private static List<String> calls(String sup, AbstractInsnNode insn) {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, sup);
        MethodNode m = method(n, "run", "()V", insn);
        ForwardCalls.apply(n, h, LegacyVersion.V1_8_9);
        return refs(m);
    }

    @Test
    void fieldsThatBecameSomethingElse() {
        String tasks = E + "ai/EntityAITasks";
        assertEquals(List.of("184 " + TASKS + ".of(" + l(tasks) + ")Ljava/util/List;"), calls("java/lang/Object", new FieldInsnNode(GETFIELD, tasks, "taskEntries", "Ljava/util/List;")));
        assertEquals(List.of("184 " + TASKS + ".set(" + l(tasks) + "Ljava/util/List;)V"), calls("java/lang/Object", new FieldInsnNode(PUTFIELD, tasks, "taskEntries", "Ljava/util/List;")));
        // 1.9's own set keeps its accessors
        assertEquals(List.of("180 " + tasks + ".taskEntries"), calls("java/lang/Object", new FieldInsnNode(GETFIELD, tasks, "taskEntries", "Ljava/util/Set;")));
        String living = E + "EntityLiving";
        assertEquals(List.of("184 " + REDIRECTS + ".serverPosY(" + l(E + "Entity") + ")I"), calls("java/lang/Object", new FieldInsnNode(GETFIELD, living, "serverPosY", "I")));
        assertEquals(List.of("184 " + REDIRECTS + ".setServerPosY(" + l(E + "Entity") + "I)V"), calls("java/lang/Object", new FieldInsnNode(PUTFIELD, living, "serverPosY", "I")));
        assertEquals(List.of("180 " + living + ".serverPosY"), calls("java/lang/Object", new FieldInsnNode(GETFIELD, living, "serverPosY", "J")));
    }

    @Test
    void callsFindTheirRowThroughTheSuperclasses() {
        String args = l(M + "world/IBlockAccess") + l(M + "util/math/BlockPos") + ")I";
        assertEquals(List.of("184 " + REDIRECTS + ".liquidLevel(" + l(M + "block/BlockLiquid") + args),
                calls(M + "block/BlockDynamicLiquid", new MethodInsnNode(INVOKEVIRTUAL, "mod/Thing", "getLevel", "(" + args, false)));
        assertEquals(List.of("184 " + REDIRECTS + ".setEquipmentDropChance(" + l(E + "EntityLiving") + "IF)V"),
                calls(E + "EntityLiving", new MethodInsnNode(INVOKEVIRTUAL, "mod/Thing", "setEquipmentDropChance", "(IF)V", false)));
        assertEquals(List.of("184 org/kylebeep/legacyconnector/v1_10_2/bridge/Redirects1102.tabIconItem(" + l(M + "creativetab/CreativeTabs") + ")" + l(M + "item/Item")),
                calls("java/lang/Object", new MethodInsnNode(INVOKEVIRTUAL, M + "creativetab/CreativeTabs", "createIcon", "()" + l(M + "item/Item"), false)));
    }

    @Test
    void renderingABlockChecksItsSides() {
        String desc = "(" + l(M + "world/IBlockAccess") + l(R + "block/model/IBakedModel") + l(M + "block/state/IBlockState") + l(M + "util/math/BlockPos") + l(R + "BufferBuilder");
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, "java/lang/Object");
        MethodNode m = method(n, "run", "()V", new MethodInsnNode(INVOKEVIRTUAL, R + "BlockModelRenderer", "renderModel", desc + ")Z", false));
        ForwardCalls.apply(n, h, LegacyVersion.V1_8_9);
        assertEquals(ICONST_1, m.instructions.getFirst().getOpcode());
        assertEquals(List.of("182 " + R + "BlockModelRenderer.renderModel" + desc + "Z)Z"), refs(m));
    }

    @Test
    void constructorsWithOtherArguments() {
        String type = l(M + "block/BlockChest$Type");
        assertEquals(List.of("184 org/kylebeep/legacyconnector/v1_8_9/bridge/Members189.chestType(I)" + type, "183 " + M + "block/BlockChest.<init>(" + type + ")V"),
                calls(M + "block/BlockChest", new MethodInsnNode(INVOKESPECIAL, M + "block/BlockChest", "<init>", "(I)V", false)));
        String v = l(R + "block/model/ItemTransformVec3f");
        assertEquals(List.of("183 " + R + "block/model/ItemCameraTransforms.<init>(" + v.repeat(8) + ")V"), calls("java/lang/Object",
                new MethodInsnNode(INVOKESPECIAL, R + "block/model/ItemCameraTransforms", "<init>", "(" + v.repeat(6) + ")V", false)));
    }

    @Test
    void theOldLabelMethodIsAskedWithItsScale() {
        String args = "(" + l(E + "Entity") + "DDDLjava/lang/String;", old = args + "FD)V", now = args + "D)V";
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, R + "entity/Render");
        MethodNode own = method(n, "renderOffsetLivingLabel", old, new MethodInsnNode(INVOKESPECIAL, R + "entity/Render", "renderOffsetLivingLabel", old, false), new InsnNode(RETURN));
        BridgeMethods.apply(n, h, LegacyVersion.V1_8_9);
        assertEquals(List.of("183 " + R + "entity/Render.renderEntityName" + now), refs(own));
        MethodNode bridge = find(n, "renderEntityName", now);
        assertNotNull(bridge);
        assertEquals(List.of("182 mod/Thing.renderOffsetLivingLabel" + old), refs(bridge));
        boolean scale = false;
        for (AbstractInsnNode i : bridge.instructions.toArray()) scale |= i instanceof LdcInsnNode ldc && Float.valueOf(0.02666667F).equals(ldc.cst);
        assertTrue(scale);
    }

    @Test
    void theArmIsTheRightOneAndTheHandTheMainOne() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, E + "EntityLivingBase");
        MethodNode arm = method(n, "arm", "()V", new MethodInsnNode(INVOKEVIRTUAL, M + "client/model/ModelBiped", "postRenderArm", "(F)V", false));
        MethodNode swing = method(n, "swingItem", "()V", new MethodInsnNode(INVOKESPECIAL, E + "EntityLivingBase", "swingItem", "()V", false), new InsnNode(RETURN));
        BridgeMethods.apply(n, h, LegacyVersion.V1_8_9);
        assertEquals(List.of("178 " + M + "util/EnumHandSide.RIGHT", "182 " + M + "client/model/ModelBiped.postRenderArm(F" + l(M + "util/EnumHandSide") + ")V"), refs(arm));
        assertEquals(List.of("178 " + M + "util/EnumHand.MAIN_HAND", "183 " + E + "EntityLivingBase.swingArm(" + l(M + "util/EnumHand") + ")V"), refs(swing));
        assertNotNull(find(n, "swingArm", "(" + l(M + "util/EnumHand") + ")V"));
    }

    @Test
    void onlyALivingEntityIsAskedOfTheOldTeamMethod() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, E + "EntityLivingBase");
        method(n, "isOnSameTeam", "(" + l(E + "EntityLivingBase") + ")Z", new InsnNode(ICONST_1), new InsnNode(IRETURN));
        BridgeMethods.apply(n, h, LegacyVersion.V1_8_9);
        MethodNode bridge = find(n, "isOnSameTeam", "(" + l(E + "Entity") + ")Z");
        assertNotNull(bridge);
        boolean asks = false;
        for (AbstractInsnNode i : bridge.instructions.toArray()) asks |= i instanceof TypeInsnNode t && t.getOpcode() == INSTANCEOF && t.desc.equals(E + "EntityLivingBase");
        assertTrue(asks);
        assertEquals("183 " + E + "EntityLivingBase.isOnSameTeam(" + l(E + "Entity") + ")Z", refs(bridge).get(0));
    }

    @Test
    void aModsMakerOfRenderChunksAnswersTheNewCall() {
        String args = l(M + "world/World") + l(R + "RenderGlobal"), chunk = l(R + "chunk/RenderChunk");
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, "java/lang/Object", R + "chunk/IRenderChunkFactory");
        method(n, "makeRenderChunk", "(" + args + l(M + "util/math/BlockPos") + "I)" + chunk, new InsnNode(ACONST_NULL), new InsnNode(ARETURN));
        BridgeMethods.apply(n, h, LegacyVersion.V1_8_9);
        assertNotNull(find(n, "create", "(" + args + "I)" + chunk));
        assertEquals(List.of("184 " + CLIENT + ".makeRenderChunk(" + l(R + "chunk/IRenderChunkFactory") + args + l(M + "util/math/BlockPos") + "I)" + chunk),
                calls("java/lang/Object", new MethodInsnNode(INVOKEINTERFACE, R + "chunk/IRenderChunkFactory", "makeRenderChunk", "(" + args + l(M + "util/math/BlockPos") + "I)" + chunk, true)));
    }

    /** The row belongs to 1.11.2, the last version whose list drew a row without the partial tick; 1.8.9 reads it too. */
    @Test
    void aListsSelectionBoxIsDrawnByTheOldOverride() {
        for (LegacyVersion version : List.of(LegacyVersion.V1_11_2, LegacyVersion.V1_8_9)) {
            Map<String, ClassInfo> shim = new HashMap<>();
            shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
            shim.put(M + "client/gui/GuiSlot", new ClassInfo(M + "client/gui/GuiSlot", "java/lang/Object", List.of(), ACC_PUBLIC));
            Hierarchy h = new Hierarchy(new ShimIndex(shim), null, Map.of(), version);
            ClassNode n = mod(h, M + "client/gui/GuiSlot");
            method(n, "drawSelectionBox", "(IIII)V", new InsnNode(RETURN));
            BridgeMethods.apply(n, h, version);
            MethodNode bridge = find(n, "drawSelectionBox", "(IIIIF)V");
            assertNotNull(bridge, version.toString());
            assertEquals(List.of("182 mod/Thing.drawSelectionBox(IIII)V"), refs(bridge));
        }
    }

    @Test
    void theMembersWithAPlainNewName() {
        ForwardMembers t = ForwardMembers.forVersion(LegacyVersion.V1_8_9);
        assertNotNull(t);
        assertEquals("getRandomModel", t.method("net/minecraft/client/renderer/block/model/WeightedBakedModel", "getAlternativeModel",
                "(J)Lnet/minecraft/client/renderer/block/model/IBakedModel;", c -> new String[0]));
        assertEquals("isUvLock", t.method("net/minecraft/client/renderer/block/model/Variant", "isUvLocked", "()Z", c -> new String[0]));
        assertEquals("equippedProgressMainHand", t.field("net/minecraft/client/renderer/ItemRenderer", "equippedProgress", c -> new String[0]));
    }
}
