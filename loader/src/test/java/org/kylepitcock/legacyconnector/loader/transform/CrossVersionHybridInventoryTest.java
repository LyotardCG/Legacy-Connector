package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.kylepitcock.legacyconnector.loader.shim.ClassInfo;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A 1.12.2 add-on's classes built on a 1.7.10 mod's classes, as Incorporeal's corporea liar on the hosted 1.7.10 Botania: a tile entity answering
 * 1.12.2's item handler capability is an {@code IInventory} for the 1.7.10 world; a corporea wrapper's {@code List<ItemStack>} overrides, the same
 * descriptor in both versions, hand the 1.7.10 caller 1.7.10 stacks.
 */
class CrossVersionHybridInventoryTest {
    private static final String OLD = "legacyconnector/v1_7_10/";
    private static final String NEW = "legacyconnector/v1_12_2/";
    private static final String TILE = "vazkii/botania/common/block/tile/string/TileRedString";
    private static final String CONTAINER = "vazkii/botania/common/block/tile/string/TileRedStringContainer";
    private static final String WRAPPED = "vazkii/botania/api/corporea/WrappedInventoryBase";
    private static final String REQUEST = "vazkii/botania/api/corporea/CorporeaRequest";
    private static final String CAP_DESC = "(L" + NEW + "net/minecraftforge/common/capabilities/Capability;L" + NEW + "net/minecraft/util/EnumFacing;)Ljava/lang/Object;";

    private static ClassNode cls(int access, String name, String superName, String... interfaces) {
        ClassNode c = new ClassNode();
        c.visit(Opcodes.V1_8, access, name, null, superName, interfaces);
        return c;
    }

    private static MethodNode method(int access, String name, String desc, String signature) {
        MethodNode m = new MethodNode(access, name, desc, signature, null);
        if ((access & Opcodes.ACC_ABSTRACT) == 0) {
            m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            m.maxStack = 1;
            m.maxLocals = 4;
        }
        return m;
    }

    private static ClassNode translate(ClassNode c, ClassNode... parents) {
        return translate(c, List.of(), parents);
    }

    private static ClassNode translate(ClassNode c, List<ClassNode> locals, ClassNode... parents) {
        Map<String, LegacyVersion> owners = new HashMap<>();
        Map<String, ClassNode> nodes = new HashMap<>();
        for (ClassNode p : parents) {
            owners.put(p.name, LegacyVersion.V1_7_10);
            nodes.put(p.name, p);
        }
        var fit = new CrossVersionFit.Result(Set.of(), owners, List.of(), owners.keySet(), CrossVersionFit.Classes.of(nodes), Map.of());
        Hierarchy hierarchy = new Hierarchy(new ShimIndex(new HashMap<String, ClassInfo>()), CrossVersionHybridInventoryTest.class.getClassLoader(), Map.of(),
                LegacyVersion.V1_12_2);
        hierarchy.addLocal(ClassInfo.of(c));
        for (ClassNode l : locals) hierarchy.addLocal(ClassInfo.of(l));
        CrossVersionCalls.apply(c, LegacyVersion.V1_12_2, fit, hierarchy, hierarchy.shim(), (v, d) -> d);
        return c;
    }

    private static MethodNode find(ClassNode c, String name, String desc) {
        for (MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m;
        return null;
    }

    @Test
    void aTileAnsweringTheItemHandlerIsAnInventoryOfTheOlderWorld() {
        ClassNode parent = cls(Opcodes.ACC_PUBLIC, TILE, OLD + "net/minecraft/tileentity/TileEntity");
        ClassNode liar = cls(Opcodes.ACC_PUBLIC, "addon/TileRedStringLiar", TILE);
        liar.methods.add(method(Opcodes.ACC_PUBLIC, "getCapability", CAP_DESC, null));
        translate(liar, parent);
        assertTrue(liar.interfaces.contains(OLD + "net/minecraft/inventory/IInventory"), liar.interfaces.toString());
        MethodNode size = find(liar, "getSizeInventory", "()I");
        assertNotNull(size);
        boolean delegates = false;
        for (AbstractInsnNode i : size.instructions) delegates |= i instanceof MethodInsnNode mi && mi.name.equals("getSizeInventory") && mi.owner.endsWith("HybridInventory1122");
        assertTrue(delegates);
        assertNotNull(find(liar, "mcc$items", "()Ljava/lang/Object;"));
        assertNotNull(find(liar, "getStackInSlot", "(I)L" + OLD + "net/minecraft/item/ItemStack;"));
    }

    @Test
    void aTileWhoseParentIsAnInventoryAlreadyKeepsIt() {
        // as the 1.7.10 jar holds it: game types under their plain names
        ClassNode parent = cls(Opcodes.ACC_PUBLIC, CONTAINER, "net/minecraft/tileentity/TileEntity", "net/minecraft/inventory/ISidedInventory");
        ClassNode tile = cls(Opcodes.ACC_PUBLIC, "addon/TileContainer", CONTAINER);
        tile.methods.add(method(Opcodes.ACC_PUBLIC, "getCapability", CAP_DESC, null));
        translate(tile, parent);
        assertFalse(tile.interfaces.contains(OLD + "net/minecraft/inventory/IInventory"));
        assertEquals(null, find(tile, "getSizeInventory", "()I"));
    }

    @Test
    void aTileWithoutTheCapabilityIsLeftAlone() {
        ClassNode parent = cls(Opcodes.ACC_PUBLIC, TILE, OLD + "net/minecraft/tileentity/TileEntity");
        ClassNode tile = cls(Opcodes.ACC_PUBLIC, "addon/TilePlain", TILE);
        translate(tile, parent);
        assertFalse(tile.interfaces.contains(OLD + "net/minecraft/inventory/IInventory"));
    }

    @Test
    void aListOfThisVersionsStacksIsAdaptedForTheOlderCaller() {
        String desc = "(L" + REQUEST + ";)Ljava/util/List;";
        ClassNode parent = cls(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, WRAPPED, "java/lang/Object");
        parent.methods.add(method(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "countItems", desc, null));
        ClassNode lying = cls(Opcodes.ACC_PUBLIC, "addon/LyingWrappedInventory", WRAPPED);
        lying.methods.add(method(Opcodes.ACC_PUBLIC, "countItems", desc, "(L" + REQUEST + ";)Ljava/util/List<L" + NEW + "net/minecraft/item/ItemStack;>;"));
        translate(lying, parent);
        assertNotNull(find(lying, "mcc$own$countItems", desc), "the override moved");
        MethodNode bridge = find(lying, "countItems", desc);
        assertNotNull(bridge);
        boolean adapts = false, calls = false;
        for (AbstractInsnNode i : bridge.instructions) {
            if (i instanceof MethodInsnNode mi && mi.name.equals("adapt")) adapts = true;
            if (i instanceof MethodInsnNode mi && mi.name.equals("mcc$own$countItems")) calls = true;
        }
        assertTrue(adapts && calls);
    }

    @Test
    void aCheckForAnInterfaceAHybridImplementsSeesThroughViews() {
        ClassNode parent = cls(Opcodes.ACC_PUBLIC, TILE, "net/minecraft/tileentity/TileEntity");
        ClassNode api = cls(Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT, "addon/ICustomWrappedInventory", "java/lang/Object");
        ClassNode liar = cls(Opcodes.ACC_PUBLIC, "addon/TileRedStringLiar", TILE, "addon/ICustomWrappedInventory");
        ClassNode hooks = cls(Opcodes.ACC_PUBLIC, "addon/Hooks", "java/lang/Object");
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "is", "(Ljava/lang/Object;)Z", null, null);
        m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.INSTANCEOF, "addon/ICustomWrappedInventory"));
        m.instructions.add(new InsnNode(Opcodes.IRETURN));
        m.maxStack = 2;
        m.maxLocals = 1;
        hooks.methods.add(m);
        translate(hooks, List.of(api, liar), parent);
        boolean seesThrough = false;
        for (AbstractInsnNode i : m.instructions) seesThrough |= i instanceof MethodInsnNode mi && mi.name.equals("is") && mi.owner.equals(CrossVersionCalls.CONVERT_OWNER);
        assertTrue(seesThrough, "the tile comes out of its world as a view");
    }
}
