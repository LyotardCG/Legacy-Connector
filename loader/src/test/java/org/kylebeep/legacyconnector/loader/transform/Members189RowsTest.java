package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.ForwardMembers;
import org.kylebeep.legacyconnector.loader.mapping.ForwardRenames;
import org.kylebeep.legacyconnector.loader.mapping.McpMappings;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Members of 1.8.9 under their name, shape or owner of 1.12.2: the rows of forward/1.8.9 on calls as a jar has them. */
class Members189RowsTest {
    private static final String S = "legacyconnector/v1_12_2/", NM = S + "net/minecraft/", NF = S + "net/minecraftforge/";
    private static final String HELPERS = "org/kylebeep/legacyconnector/v1_8_9/bridge/Members189.";
    private static final LegacyVersion V = LegacyVersion.V1_8_9;

    private static Hierarchy hierarchy() {
        return new Hierarchy(ShimIndex.empty(), null, Map.of(), V);
    }

    private static List<String> body(AbstractInsnNode... insns) {
        ClassNode node = new ClassNode();
        node.name = "my/Mod";
        node.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "run", "()V", null, null);
        for (AbstractInsnNode i : insns) m.instructions.add(i);
        node.methods.add(m);
        Hierarchy h = hierarchy();
        h.addLocal(new ClassInfo("my/Tile", NM + "tileentity/TileEntityChest", List.of(), Opcodes.ACC_PUBLIC));
        ForwardCalls.apply(node, h, V);
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            if (i instanceof MethodInsnNode c) out.add(c.getOpcode() + " " + c.owner + "." + c.name + c.desc);
            else if (i instanceof FieldInsnNode f) out.add(f.getOpcode() + " " + f.owner + "." + f.name + ":" + f.desc);
            else if (!(i instanceof VarInsnNode)) out.add("op" + i.getOpcode());
        }
        return out;
    }

    private static LegacyRemapper remapper() {
        LegacyRemapper r = new LegacyRemapper(LegacyVersion.V1_12_2, McpMappings.forVersion(V), new ShimIndex(Map.of()), null);
        r.sourceRenames(ForwardRenames.forVersion(V));
        r.sourceMembers(ForwardMembers.forVersion(V));
        r.notchLocals(Map.of("mod/Tile", new String[] {"net/minecraft/tileentity/TileEntity"}));
        return r;
    }

    /** Two fields that ended under one name are told apart by their type. */
    @Test
    void theListAndTheMapOfLoadedChunks() {
        String provider = NM + "world/gen/ChunkProviderServer", map = "L" + NM + "util/LongHashMap;";
        List<String> b = body(new FieldInsnNode(Opcodes.GETFIELD, provider, "loadedChunks", map),
                new FieldInsnNode(Opcodes.GETFIELD, provider, "loadedChunks", "Ljava/util/List;"));
        assertEquals("184 " + HELPERS + "loadedChunkMap(L" + provider + ";)" + map, b.get(0));
        assertTrue(b.get(1).startsWith("184 org/kylebeep/legacyconnector/") && b.get(1).endsWith(")Ljava/util/List;"), b.get(1));
        ForwardMembers table = ForwardMembers.forVersion(V);
        assertNotNull(table.fieldCallRule("net/minecraft/world/gen/ChunkProviderServer", "loadedChunks", "Ljava/util/List;"));
        assertEquals(null, table.fieldCallRule("net/minecraft/world/gen/ChunkProviderServer", "loadedChunks", "I"));
    }

    @Test
    void statisticsAreReadUnderTheirNamesOfToday() {
        String list = NM + "stats/StatList", stat = "L" + NM + "stats/StatBase;";
        assertEquals(List.of("178 " + list + ".DEATHS:" + stat, "178 " + list + ".CRAFTS_STATS:[" + stat, "178 " + NM + "util/SoundCategory.HOSTILE:L" + NM + "util/SoundCategory;"),
                body(new FieldInsnNode(Opcodes.GETSTATIC, list, "deathsStat", stat), new FieldInsnNode(Opcodes.GETSTATIC, list, "objectCraftStats", "[" + stat),
                        new FieldInsnNode(Opcodes.GETSTATIC, NM + "util/SoundCategory", "MOBS", "L" + NM + "util/SoundCategory;")));
    }

    @Test
    void aChestsTypeIsANumberForTheMod() {
        String chest = NM + "tileentity/TileEntityChest";
        assertEquals("184 " + HELPERS + "chestTypeNumber(L" + chest + ";)I", body(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "my/Tile", "getChestType", "()I")).get(0));
        List<String> made = body(new InsnNode(Opcodes.ICONST_1), new MethodInsnNode(Opcodes.INVOKESPECIAL, chest, "<init>", "(I)V", false));
        assertTrue(made.contains("184 " + HELPERS + "chestType(I)L" + NM + "block/BlockChest$Type;"), made.toString());
        assertEquals("183 " + chest + ".<init>(L" + NM + "block/BlockChest$Type;)V", made.get(made.size() - 1));
    }

    @Test
    void anIconOfAMapIsCopiedPartByPart() {
        String icon = NM + "world/storage/MapDecoration";
        List<String> copied = body(new MethodInsnNode(Opcodes.INVOKESPECIAL, icon, "<init>", "(L" + icon + ";)V", false));
        assertEquals(List.of("184 " + HELPERS + "iconOf(L" + icon + ";)L" + icon + "$Type;", "184 " + HELPERS + "iconX(L" + icon + ";)B",
                "184 " + HELPERS + "iconY(L" + icon + ";)B", "184 " + HELPERS + "iconRotation(L" + icon + ";)B",
                "183 " + icon + ".<init>(L" + icon + "$Type;BBB)V"), copied);
    }

    @Test
    void theHooksOfAnItemKeepTheStack() {
        String item = NM + "item/Item", args = "L" + NM + "item/ItemStack;L" + NM + "entity/player/EntityPlayer;L" + NM + "entity/EntityLivingBase;)Z";
        assertEquals(List.of("184 " + HELPERS + "itemInteraction(L" + item + ";" + args),
                body(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, item, "itemInteractionForEntity", "(" + args)));
    }

    /** An override's super call goes to the game's own method in its 1.12.2 shape; a call on another item keeps the stack it was given. */
    @Test
    void anItemsUseReachesTheGames() {
        String block = NM + "item/ItemBlock", stack = "L" + NM + "item/ItemStack;", player = "L" + NM + "entity/player/EntityPlayer;", world = "L" + NM + "world/World;";
        String at = "L" + NM + "util/math/BlockPos;", side = "L" + NM + "util/EnumFacing;", hand = "L" + NM + "util/EnumHand;";
        String use = "(" + stack + player + world + at + side + "FFF)Z", click = "(" + stack + world + player + ")" + stack;
        ClassNode node = new ClassNode();
        node.name = "my/Marker";
        node.superName = block;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "onItemUse", use, null, null);
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, block, "onItemUse", use, false));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, block, "onItemUse", use, false));
        node.methods.add(m);
        MethodNode c = new MethodNode(Opcodes.ACC_PUBLIC, "onItemRightClick", click, null, null);
        c.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, block, "onItemRightClick", click, false));
        c.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, NM + "item/Item", "onItemRightClick", click, false));
        node.methods.add(c);
        Hierarchy h = hierarchy();
        h.addLocal(new ClassInfo(block, NM + "item/Item", List.of(), Opcodes.ACC_PUBLIC));
        h.addLocal(ClassInfo.of(node));
        BridgeMethods.apply(node, h, V);
        ForwardCalls.apply(node, h, V);
        assertEquals(List.of("183 " + block + ".onItemUse(" + player + world + at + hand + side + "FFF)L" + NM + "util/EnumActionResult;",
                "184 org/kylebeep/legacyconnector/v1_8_9/bridge/Redirects189.used(Ljava/lang/Object;)Z",
                "184 " + HELPERS + "itemUse(L" + NM + "item/Item;" + use.substring(1)), calls(m));
        assertEquals(List.of("183 " + block + ".onItemRightClick(" + world + player + hand + ")L" + NM + "util/ActionResult;",
                "184 org/kylebeep/legacyconnector/v1_8_9/bridge/Redirects189.resultStack(Ljava/lang/Object;)Ljava/lang/Object;",
                "184 " + HELPERS + "itemRightClick(L" + NM + "item/Item;" + click.substring(1)), calls(c));
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c) out.add(c.getOpcode() + " " + c.owner + "." + c.name + c.desc);
        return out;
    }

    @Test
    void aRegistryDelegatesTwoNames() {
        LegacyRemapper r = remapper();
        String delegate = "net/minecraftforge/fml/common/registry/RegistryDelegate";
        assertEquals("name", r.mapMethodName(delegate, "getResourceName", "()Lnet/minecraft/util/ResourceLocation;"));
        assertEquals("184 " + HELPERS + "delegateName(L" + NF + "registries/IRegistryDelegate;)Ljava/lang/String;",
                body(new MethodInsnNode(Opcodes.INVOKEINTERFACE, NF + "registries/IRegistryDelegate", "name", "()Ljava/lang/String;", true)).get(0));
    }

    @Test
    void theDescriptionPacketIsTheModsToOverride() {
        LegacyRemapper r = remapper();
        assertEquals("mcc$getDescriptionPacket", r.mapMethodName("mod/Tile", "func_145844_m", "()Lnet/minecraft/network/Packet;"));
    }

    @Test
    void theInnerPacketsFollowTheirPacket() {
        LegacyRemapper r = remapper();
        String p = "net/minecraft/network/play/client/";
        assertEquals(NM + "network/play/client/CPacketPlayer$Position", r.map(p + "C03PacketPlayer$C04PacketPlayerPosition"));
        assertEquals(NM + "network/play/client/CPacketPlayer$Rotation", r.map(p + "C03PacketPlayer$C05PacketPlayerLook"));
        assertEquals(NM + "network/play/client/CPacketPlayer$PositionRotation", r.map(p + "C03PacketPlayer$C06PacketPlayerPosLook"));
        assertEquals(NM + "network/play/client/CPacketClientStatus$State", r.map(p + "C16PacketClientStatus$EnumState"));
        assertEquals(NM + "world/storage/MapDecoration", r.map("net/minecraft/util/Vec4b"));
    }

    /** A path finding processor's start is told the entity as Entity in 1.8, as EntityLiving since 1.9. */
    @Test
    void aNodeProcessorIsInitialisedUnderItsNewName() {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "my/Swim";
        node.superName = NM + "pathfinding/NodeProcessor";
        String old = "(L" + NM + "world/IBlockAccess;L" + NM + "entity/Entity;)V", now = "(L" + NM + "world/IBlockAccess;L" + NM + "entity/EntityLiving;)V";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "initProcessor", old, null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, node.superName, "initProcessor", old, false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(m);
        Hierarchy h = hierarchy();
        h.addLocal(new ClassInfo(node.name, node.superName, List.of(), Opcodes.ACC_PUBLIC));
        BridgeMethods.apply(node, h, V);
        assertTrue(node.methods.stream().anyMatch(x -> x.name.equals("init") && x.desc.equals(now)), "the game's hook reaches the mod's method");
        List<String> called = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c) called.add(c.getOpcode() + " " + c.owner + "." + c.name + c.desc);
        assertEquals("183 " + node.superName + ".init" + now, called.get(called.size() - 1), called.toString());
    }

    /** An entity's own travelToDimension is asked, and so is the game's by a call. */
    @Test
    void anEntityTravelsUnderItsNewName() {
        String entity = NM + "entity/Entity", now = "(I)L" + entity + ";";
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "my/Boss";
        node.superName = entity;
        MethodNode own = new MethodNode(Opcodes.ACC_PUBLIC, "travelToDimension", "(I)V", null, null);
        own.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        own.instructions.add(new VarInsnNode(Opcodes.ILOAD, 1));
        own.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, entity, "travelToDimension", "(I)V", false));
        own.instructions.add(new InsnNode(Opcodes.RETURN));
        MethodNode call = new MethodNode(Opcodes.ACC_PUBLIC, "back", "(L" + NM + "entity/player/EntityPlayerMP;)V", null, null);
        call.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        call.instructions.add(new InsnNode(Opcodes.ICONST_0));
        call.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, NM + "entity/player/EntityPlayerMP", "travelToDimension", "(I)V", false));
        call.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(own);
        node.methods.add(call);
        Hierarchy h = hierarchy();
        h.addLocal(new ClassInfo(node.name, node.superName, List.of(), Opcodes.ACC_PUBLIC));
        h.addLocal(new ClassInfo(NM + "entity/player/EntityPlayerMP", entity, List.of(), Opcodes.ACC_PUBLIC));
        BridgeMethods.apply(node, h, V);
        ForwardCalls.apply(node, h, V);
        assertTrue(node.methods.stream().anyMatch(x -> x.name.equals("changeDimension") && x.desc.equals(now)), "the game's call reaches the mod's method");
        for (MethodNode m : List.of(own, call)) {
            AbstractInsnNode last = m.instructions.getLast();
            assertEquals(Opcodes.POP, last.getPrevious().getOpcode(), "1.8 answered nothing");
            MethodInsnNode c = (MethodInsnNode) last.getPrevious().getPrevious();
            assertEquals("changeDimension" + now, c.name + c.desc);
        }
    }
}
