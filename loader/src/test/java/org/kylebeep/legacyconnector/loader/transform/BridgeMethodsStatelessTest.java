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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** The hooks older mods override in a shape 1.12 no longer calls: without a block state, with a Block, with a narrower type, without a slot. */
class BridgeMethodsStatelessTest implements Opcodes {
    private static final String P = "legacyconnector/v1_12_2/net/minecraft/";
    private static final String BLOCK = P + "block/Block", ITEM = P + "item/Item", STACK = P + "item/ItemStack";
    private static final String STATE = P + "block/state/IBlockState", WORLD = P + "world/World", ACCESS = P + "world/IBlockAccess";
    private static final String POS = P + "util/math/BlockPos", PLAYER = P + "entity/player/EntityPlayer", LIVING = P + "entity/EntityLivingBase";
    private static final String CONTAINER = P + "inventory/Container", CLICK = P + "inventory/ClickType", ENTITY = P + "entity/Entity", SOUND = P + "util/SoundEvent";
    private static final String SLOT = P + "inventory/EntityEquipmentSlot", MAP = "com/google/common/collect/Multimap";

    private static String l(String c) {
        return "L" + c + ";";
    }

    private static Hierarchy hierarchy() {
        Map<String, ClassInfo> shim = new HashMap<>();
        for (String c : List.of(BLOCK, ITEM, STACK, STATE, WORLD, ACCESS, POS, PLAYER, LIVING, SLOT, CONTAINER, CLICK, ENTITY, SOUND, P + "util/EnumFacing")) shim.put(c, new ClassInfo(c, "java/lang/Object", List.of(), ACC_PUBLIC));
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
        return new Hierarchy(new ShimIndex(shim), null, Map.of(), LegacyVersion.V1_8_9);
    }

    private static ClassNode mod(Hierarchy h, String sup, String name, String desc, AbstractInsnNode... body) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "mod/Thing";
        n.superName = sup;
        MethodNode m = new MethodNode(ACC_PUBLIC, name, desc, null, null);
        for (AbstractInsnNode i : body) m.instructions.add(i);
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 8;
        m.maxStack = 8;
        n.methods.add(m);
        h.addLocal(ClassInfo.of(n));
        return n;
    }

    private static MethodNode find(ClassNode n, String name, String desc) {
        for (MethodNode m : n.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m;
        return null;
    }

    private static List<String> ops(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) {
            if (i instanceof MethodInsnNode c) out.add(c.getOpcode() + " " + c.name + c.desc);
            else if (i instanceof FieldInsnNode f) out.add(f.getOpcode() + " " + f.name);
            else if (i instanceof TypeInsnNode t && t.getOpcode() == INSTANCEOF) out.add("instanceof " + t.desc);
        }
        return out;
    }

    @Test
    void aStatelessHookGetsTheShapeWithAStateAndItsSuperCallPassesTheDefaultState() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, BLOCK, "canProvidePower", "()Z", new VarInsnNode(ALOAD, 0),
                new MethodInsnNode(INVOKESPECIAL, BLOCK, "canProvidePower", "()Z", false), new InsnNode(POP));
        assertEquals(2, BridgeMethods.apply(n, h, LegacyVersion.V1_8_9));
        String now = "(" + l(STATE) + ")Z";
        assertEquals(List.of(INVOKEVIRTUAL + " canProvidePower()Z"), ops(find(n, "canProvidePower", now)));
        assertEquals(List.of(INVOKEVIRTUAL + " getDefaultState()" + l(STATE), INVOKESPECIAL + " canProvidePower" + now), ops(find(n, "canProvidePower", "()Z")));
    }

    /** Hosted as 1.12.2, but a sound without a namespace in a 1.8.9 jar's sounds.json is the mod's own. */
    @Test
    void bareSoundNamesOfOneEightJarsAreTheModsOwn() {
        assertEquals(false, LegacyJarTransformer.bareSoundsAreVanilla(LegacyVersion.V1_12_2, LegacyVersion.V1_8_9));
        assertEquals(true, LegacyJarTransformer.bareSoundsAreVanilla(LegacyVersion.V1_12_2, LegacyVersion.V1_9_4));
        assertEquals(true, LegacyJarTransformer.bareSoundsAreVanilla(LegacyVersion.V1_12_2, null));
        assertEquals(false, LegacyJarTransformer.bareSoundsAreVanilla(LegacyVersion.V1_7_10, null));
    }

    @Test
    void anItemHookThatTookTheBlockReadsItFromTheState() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, ITEM, "getDestroySpeed", "(" + l(STACK) + l(BLOCK) + ")F");
        assertEquals(1, BridgeMethods.apply(n, h, LegacyVersion.V1_8_9));
        MethodNode b = find(n, "getDestroySpeed", "(" + l(STACK) + l(STATE) + ")F");
        assertNotNull(b);
        assertEquals(List.of(INVOKEINTERFACE + " getBlock()" + l(BLOCK), INVOKEVIRTUAL + " getDestroySpeed(" + l(STACK) + l(BLOCK) + ")F"), ops(b));
    }

    @Test
    void aHookThatTookThePlayerLeavesOtherEntitiesToTheShim() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, ITEM, "onUsingTick", "(" + l(STACK) + l(PLAYER) + "I)V");
        assertEquals(1, BridgeMethods.apply(n, h, LegacyVersion.V1_8_9));
        String now = "(" + l(STACK) + l(LIVING) + "I)V";
        assertEquals(List.of("instanceof " + PLAYER, INVOKESPECIAL + " onUsingTick" + now, INVOKEVIRTUAL + " onUsingTick(" + l(STACK) + l(PLAYER) + "I)V"),
                ops(find(n, "onUsingTick", now)));
    }

    @Test
    void modifiersWithoutASlotCountInOneSlotOnly() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, ITEM, "getItemAttributeModifiers", "()" + l(MAP));
        assertEquals(1, BridgeMethods.apply(n, h, LegacyVersion.V1_8_9));
        String now = "(" + l(SLOT) + ")" + l(MAP);
        assertEquals(List.of(INVOKESTATIC + " modifiersApply(Ljava/lang/Object;Ljava/lang/Object;)Z", INVOKESPECIAL + " getItemAttributeModifiers" + now,
                INVOKEVIRTUAL + " getItemAttributeModifiers()" + l(MAP)), ops(find(n, "getItemAttributeModifiers", now)));
    }

    @Test
    void aContainersSuperClickPassesTheModeAsAClickType() {
        Hierarchy h = hierarchy();
        String old = "(III" + l(PLAYER) + ")" + l(STACK), now = "(II" + l(CLICK) + l(PLAYER) + ")" + l(STACK);
        ClassNode n = mod(h, CONTAINER, "slotClick", old, new VarInsnNode(ALOAD, 0), new VarInsnNode(ILOAD, 1), new VarInsnNode(ILOAD, 2), new VarInsnNode(ILOAD, 3),
                new VarInsnNode(ALOAD, 4), new MethodInsnNode(INVOKESPECIAL, CONTAINER, "slotClick", old, false), new InsnNode(POP));
        assertEquals(2, BridgeMethods.apply(n, h, LegacyVersion.V1_8_9));
        assertEquals(List.of(INVOKESTATIC + " clickType(I)Ljava/lang/Object;", INVOKESPECIAL + " slotClick" + now), ops(find(n, "slotClick", old)));
        assertEquals(List.of(INVOKEVIRTUAL + " ordinal()I", INVOKEVIRTUAL + " slotClick" + old), ops(find(n, "slotClick", now)));
    }

    @Test
    void armourSlotsAreNumberedAsEachHookCountedThem() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, ITEM, "getArmorTexture", "(" + l(STACK) + l(ENTITY) + "ILjava/lang/String;)Ljava/lang/String;");
        assertEquals(1, BridgeMethods.apply(n, h, LegacyVersion.V1_8_9));
        assertEquals(INVOKESTATIC + " slotIndexOf(Ljava/lang/Object;)I", ops(find(n, "getArmorTexture", "(" + l(STACK) + l(ENTITY) + l(SLOT) + "Ljava/lang/String;)Ljava/lang/String;")).get(0));
        h = hierarchy();
        n = mod(h, ITEM, "isValidArmor", "(" + l(STACK) + "I" + l(ENTITY) + ")Z");
        assertEquals(1, BridgeMethods.apply(n, h, LegacyVersion.V1_8_9));
        assertEquals(INVOKESTATIC + " armorTypeOf(Ljava/lang/Object;)I", ops(find(n, "isValidArmor", "(" + l(STACK) + l(SLOT) + l(ENTITY) + ")Z")).get(0));
    }

    @Test
    void aHookWithAPositionPassesTheStateThere() {
        Hierarchy h = hierarchy();
        String old = "(" + l(ACCESS) + l(POS) + ")Z";
        ClassNode n = mod(h, BLOCK, "isLeaves", old, new VarInsnNode(ALOAD, 0), new VarInsnNode(ALOAD, 1), new VarInsnNode(ALOAD, 2),
                new MethodInsnNode(INVOKESPECIAL, BLOCK, "isLeaves", old, false), new InsnNode(POP));
        assertEquals(2, BridgeMethods.apply(n, h, LegacyVersion.V1_8_9));
        assertEquals(List.of(INVOKESTATIC + " stateAt(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;",
                INVOKESPECIAL + " isLeaves(" + l(STATE) + l(ACCESS) + l(POS) + ")Z"), ops(find(n, "isLeaves", old)));
    }

    @Test
    void aMobsSuperSoundIsAName() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, LIVING, "getDeathSound", "()Ljava/lang/String;", new VarInsnNode(ALOAD, 0),
                new MethodInsnNode(INVOKESPECIAL, LIVING, "getDeathSound", "()Ljava/lang/String;", false), new InsnNode(POP));
        assertEquals(2, BridgeMethods.apply(n, h, LegacyVersion.V1_8_9));
        assertEquals(List.of(INVOKESPECIAL + " getDeathSound()" + l(SOUND), INVOKESTATIC + " soundName(Ljava/lang/Object;)Ljava/lang/Object;"), ops(find(n, "getDeathSound", "()Ljava/lang/String;")));
        assertEquals(List.of(INVOKEVIRTUAL + " getDeathSound()Ljava/lang/String;", INVOKESTATIC + " soundOf(Ljava/lang/Object;)Ljava/lang/Object;"), ops(find(n, "getDeathSound", "()" + l(SOUND))));
    }

    @Test
    void aStaticHelperDoesNotPassByTheModsOwnMethod() {
        Hierarchy h = hierarchy();
        String name = "setRegistryName", desc = "(Ljava/lang/String;)" + l(BLOCK);
        ClassNode own = mod(h, BLOCK, name, desc, new VarInsnNode(ALOAD, 0), new InsnNode(ACONST_NULL), new MethodInsnNode(INVOKEVIRTUAL, "mod/Thing", name, desc, false), new InsnNode(POP));
        assertEquals(0, ForwardCalls.apply(own, h, LegacyVersion.V1_8_9));
        h = hierarchy();
        ClassNode other = mod(h, BLOCK, "init", "()V", new VarInsnNode(ALOAD, 0), new InsnNode(ACONST_NULL), new MethodInsnNode(INVOKEVIRTUAL, "mod/Thing", name, desc, false), new InsnNode(POP));
        assertEquals(1, ForwardCalls.apply(other, h, LegacyVersion.V1_8_9));
        assertEquals(INVOKESTATIC, other.methods.get(0).instructions.get(2).getOpcode());
    }

    @Test
    void aClassThatDoesNotOverrideGetsNothing() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, BLOCK, "helper", "()V");
        assertEquals(0, BridgeMethods.apply(n, h, LegacyVersion.V1_8_9));
        assertEquals(1, n.methods.size());
    }

    @Test
    void aSideTheModCallsSolidIsAskedWithTheState() {
        Hierarchy h = hierarchy();
        String old = "(" + l(ACCESS) + l(POS) + l(P + "util/EnumFacing") + ")Z", now = "(" + l(STATE) + old.substring(1);
        ClassNode n = mod(h, BLOCK, "isSideSolid", old);
        assertEquals(1, BridgeMethods.apply(n, h, LegacyVersion.V1_8_9));
        assertEquals(List.of(INVOKEVIRTUAL + " isSideSolid" + old), ops(find(n, "isSideSolid", now)));
    }

    /** The rows every version before 1.12 shares: a list draws its rows, a text field sees the click. */
    @Test
    void whatOneTwelveChangedIsBridgedForEveryOlderVersion() {
        String gui = P + "client/gui/GuiSlot", field = P + "client/gui/GuiTextField";
        for (LegacyVersion v : List.of(LegacyVersion.V1_8_9, LegacyVersion.V1_9_4, LegacyVersion.V1_10_2, LegacyVersion.V1_11_2)) {
            Map<String, ClassInfo> shim = new HashMap<>();
            for (String c : List.of(gui, field, STACK)) shim.put(c, new ClassInfo(c, "java/lang/Object", List.of(), ACC_PUBLIC));
            shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
            Hierarchy h = new Hierarchy(new ShimIndex(shim), null, Map.of(), v);
            ClassNode list = mod(h, gui, "drawSlot", "(IIIIII)V");
            assertEquals(1, BridgeMethods.apply(list, h, v), v.id());
            assertEquals(List.of(INVOKEVIRTUAL + " drawSlot(IIIIII)V"), ops(find(list, "drawSlot", "(IIIIIIF)V")));
            ClassNode box = mod(h, field, "mouseClicked", "(III)V", new VarInsnNode(ALOAD, 0), new VarInsnNode(ILOAD, 1), new VarInsnNode(ILOAD, 2), new VarInsnNode(ILOAD, 3),
                    new MethodInsnNode(INVOKESPECIAL, field, "mouseClicked", "(III)V", false));
            assertEquals(2, BridgeMethods.apply(box, h, v), v.id());
            assertEquals(List.of(INVOKESPECIAL + " mouseClicked(III)Z"), ops(find(box, "mouseClicked", "(III)V")));
            assertNotNull(find(box, "mouseClicked", "(III)Z"));
        }
    }

    @Test
    void aWorldListenerHearsBlockChangesAndSounds() {
        String listener = P + "world/IWorldEventListener", category = P + "util/SoundCategory";
        Map<String, ClassInfo> shim = new HashMap<>();
        for (String c : List.of(WORLD, POS, STATE, PLAYER, SOUND, category)) shim.put(c, new ClassInfo(c, "java/lang/Object", List.of(), ACC_PUBLIC));
        shim.put(listener, new ClassInfo(listener, "java/lang/Object", List.of(), ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT));
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
        Hierarchy h = new Hierarchy(new ShimIndex(shim), null, Map.of(), LegacyVersion.V1_8_9);
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "mod/Listener";
        n.superName = "java/lang/Object";
        n.interfaces.add(listener);
        for (String[] m : new String[][] {{"markBlockForUpdate", "(" + l(POS) + ")V"}, {"playSound", "(Ljava/lang/String;DDDFF)V"}}) {
            MethodNode node = new MethodNode(ACC_PUBLIC, m[0], m[1], null, null);
            node.instructions.add(new InsnNode(RETURN));
            n.methods.add(node);
        }
        h.addLocal(ClassInfo.of(n));
        assertEquals(2, BridgeMethods.apply(n, h, LegacyVersion.V1_8_9));
        assertEquals(List.of(INVOKEVIRTUAL + " markBlockForUpdate(" + l(POS) + ")V"),
                ops(find(n, "notifyBlockUpdate", "(" + l(WORLD) + l(POS) + l(STATE) + l(STATE) + "I)V")));
        assertEquals(List.of(INVOKESTATIC + " soundName(Ljava/lang/Object;)Ljava/lang/Object;", INVOKEVIRTUAL + " playSound(Ljava/lang/String;DDDFF)V"),
                ops(find(n, "playSoundToAllNearExcept", "(" + l(PLAYER) + l(SOUND) + l(category) + "DDDFF)V")));
    }

    /** Armour layers counted slots from the feet: the layer's texture question of another class, and a mod's own layer. */
    @Test
    void anArmourLayerIsAskedWithTheSlot() {
        String layers = P + "client/renderer/entity/layers/", base = layers + "LayerArmorBase", biped = layers + "LayerBipedArmor", slot = P + "inventory/EntityEquipmentSlot";
        String entity = P + "entity/Entity", model = P + "client/model/ModelBase", location = P + "util/ResourceLocation";
        Map<String, ClassInfo> shim = new HashMap<>();
        for (String c : List.of(base, slot, entity, STACK, model, location)) shim.put(c, new ClassInfo(c, "java/lang/Object", List.of(), ACC_PUBLIC));
        shim.put(biped, new ClassInfo(biped, base, List.of(), ACC_PUBLIC));
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
        Hierarchy h = new Hierarchy(new ShimIndex(shim), null, Map.of(), LegacyVersion.V1_8_9);
        String old = "(" + l(entity) + l(STACK) + "ILjava/lang/String;)" + l(location);
        String now = "(" + l(entity) + l(STACK) + l(slot) + "Ljava/lang/String;)" + l(location);
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "mod/Robot";
        n.superName = "java/lang/Object";
        MethodNode ask = new MethodNode(ACC_PUBLIC, "ask", "(" + l(biped) + old.substring(1), null, null);
        for (int i = 1; i <= 3; i++) ask.instructions.add(new VarInsnNode(ALOAD, i));
        ask.instructions.add(new VarInsnNode(ILOAD, 4));
        ask.instructions.add(new VarInsnNode(ALOAD, 5));
        ask.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, biped, "getArmorResource", old, false));
        ask.instructions.add(new InsnNode(ARETURN));
        n.methods.add(ask);
        h.addLocal(ClassInfo.of(n));
        assertEquals(1, BridgeMethods.apply(n, h, LegacyVersion.V1_8_9));
        assertEquals(List.of(INVOKESTATIC + " slotOfIndex(I)Ljava/lang/Object;", INVOKEVIRTUAL + " getArmorResource" + now), ops(ask));

        ClassNode own = mod(h, base, "setModelPartVisible", "(" + l(model) + "I)V");
        assertEquals(1, BridgeMethods.apply(own, h, LegacyVersion.V1_8_9));
        assertEquals(List.of(INVOKESTATIC + " slotIndexOf(Ljava/lang/Object;)I", INVOKEVIRTUAL + " setModelPartVisible(" + l(model) + "I)V"),
                ops(find(own, "setModelSlotVisible", "(" + l(model) + l(slot) + ")V")));
    }
}
