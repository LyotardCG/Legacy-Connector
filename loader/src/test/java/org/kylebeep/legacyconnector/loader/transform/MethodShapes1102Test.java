package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.McpMappings;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.synth.SynthDemand;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Members of 1.9.4 to 1.11.2 whose parameters, return type or field type 1.12.2 changed. */
class MethodShapes1102Test implements Opcodes {
    private static final String P = "legacyconnector/v1_12_2/", S = P + "net/minecraft/";
    private static final String BLOCK = S + "block/Block", ITEM = S + "item/Item", ITEM_BLOCK = S + "item/ItemBlock", MULTI = S + "item/ItemMultiTexture", STACK = S + "item/ItemStack", ENTITY = S + "entity/Entity",
            PLAYER = S + "entity/player/EntityPlayer", FAKE = P + "net/minecraftforge/common/util/FakePlayer", DROP = S + "entity/item/EntityItem", HAND = S + "util/EnumHand", RESULT = S + "util/EnumActionResult",
            VEC = S + "util/math/Vec3d", LIST = S + "util/NonNullList", CONTAINER = S + "inventory/Container", FACTORY = P + "net/minecraftforge/event/ForgeEventFactory", FURNACE = S + "tileentity/TileEntityFurnace",
            KEY = S + "client/settings/KeyBinding", ELYTRA = S + "client/renderer/entity/layers/LayerElytra", RENDER_PLAYER = S + "client/renderer/entity/RenderPlayer", HELPER = P + "net/minecraftforge/client/model/ModelProcessingHelper", SLIME = S + "entity/monster/EntitySlime";
    private static final String R1102 = "org/kylebeep/legacyconnector/v1_10_2/bridge/Redirects1102.", R194 = "org/kylebeep/legacyconnector/v1_9_4/bridge/Redirects194.";
    private static final List<LegacyVersion> TO_1102 = List.of(LegacyVersion.V1_10_2, LegacyVersion.V1_9_4, LegacyVersion.V1_8_9);

    private static Hierarchy hierarchy() {
        Map<String, ClassInfo> shim = new HashMap<>();
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
        for (String c : List.of(BLOCK, ITEM, STACK, ENTITY, HAND, RESULT, VEC, CONTAINER, FACTORY, FURNACE, KEY, ELYTRA, RENDER_PLAYER, HELPER)) shim.put(c, new ClassInfo(c, "java/lang/Object", List.of(), ACC_PUBLIC));
        shim.put(LIST, new ClassInfo(LIST, "java/util/AbstractList", List.of("java/util/List"), ACC_PUBLIC));
        shim.put(ITEM_BLOCK, new ClassInfo(ITEM_BLOCK, ITEM, List.of(), ACC_PUBLIC));
        shim.put(MULTI, new ClassInfo(MULTI, ITEM_BLOCK, List.of(), ACC_PUBLIC));
        shim.put(MULTI + "$Mapper", new ClassInfo(MULTI + "$Mapper", "java/lang/Object", List.of(), ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT));
        shim.put(PLAYER, new ClassInfo(PLAYER, ENTITY, List.of(), ACC_PUBLIC));
        shim.put(S + "util/SoundEvent", new ClassInfo(S + "util/SoundEvent", "java/lang/Object", List.of(), ACC_PUBLIC));
        shim.put(SLIME, new ClassInfo(SLIME, ENTITY, List.of(), ACC_PUBLIC));
        shim.put(FAKE, new ClassInfo(FAKE, PLAYER, List.of(), ACC_PUBLIC));
        shim.put(DROP, new ClassInfo(DROP, ENTITY, List.of(), ACC_PUBLIC));
        return new Hierarchy(new ShimIndex(shim), null, Map.of(), LegacyVersion.V1_12_2);
    }

    /** {@code class mod/Thing extends superName} with one method of that name and shape holding the instructions. */
    private static ClassNode thing(String superName, String name, String desc, AbstractInsnNode... insns) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "mod/Thing";
        n.superName = superName;
        MethodNode m = new MethodNode(ACC_PUBLIC, name, desc, null, null);
        for (AbstractInsnNode i : insns) m.instructions.add(i);
        n.methods.add(m);
        return n;
    }

    private static List<String> body(ClassNode n, String name, String desc) {
        List<MethodNode> found = n.methods.stream().filter(x -> x.name.equals(name) && x.desc.equals(desc)).toList();
        assertEquals(1, found.size(), name + desc + " in " + n.methods.stream().map(x -> x.name + x.desc).toList());
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i : found.get(0).instructions) {
            if (i instanceof MethodInsnNode c) out.add(c.owner + "." + c.name + c.desc);
            else if (i instanceof FieldInsnNode f) out.add(f.owner + "." + f.name + ":" + f.desc);
            else if (i instanceof TypeInsnNode t) out.add("cast " + t.desc);
            else if (i instanceof VarInsnNode v && v.getOpcode() == ALOAD) out.add("aload " + v.var);
        }
        return out;
    }

    private static int passes(ClassNode n, LegacyVersion v) {
        Hierarchy h = hierarchy();
        h.addLocal(ClassInfo.of(n));
        return ForwardRedirects.apply(n, v, h) + BridgeMethods.apply(n, h, v) + ForwardCalls.apply(n, h, v);
    }

    /** What becomes of one call made by a mod class. */
    private static List<String> call(LegacyVersion v, String superName, int op, String owner, String name, String desc) {
        ClassNode n = thing(superName, "run", "()V", new MethodInsnNode(op, owner, name, desc, false));
        passes(n, v);
        return body(n, "run", "()V");
    }

    private static List<String> read(LegacyVersion v, int op, String owner, String name, String desc) {
        ClassNode n = thing("java/lang/Object", "run", "()V", new FieldInsnNode(op, owner, name, desc));
        passes(n, v);
        return body(n, "run", "()V");
    }

    @Test
    void aBlockItemsNameSetterAnsweredTheBlockItem() {
        String old = "(Ljava/lang/String;)L" + ITEM_BLOCK + ";", now = "(Ljava/lang/String;)L" + ITEM + ";";
        for (LegacyVersion v : TO_1102)
            assertEquals(List.of(ITEM_BLOCK + ".setTranslationKey" + now, "cast " + ITEM_BLOCK), call(v, "java/lang/Object", INVOKEVIRTUAL, ITEM_BLOCK, "setTranslationKey", old), v.id());
        assertEquals(List.of(ITEM_BLOCK + ".setTranslationKey" + old), call(LegacyVersion.V1_11_2, "java/lang/Object", INVOKEVIRTUAL, ITEM_BLOCK, "setTranslationKey", old));
        // an override comes with the compiler's method of the shape 1.12 asks: no second one
        ClassNode n = thing(ITEM_BLOCK, "setTranslationKey", old, new InsnNode(ACONST_NULL), new InsnNode(ARETURN));
        MethodNode compilers = new MethodNode(ACC_PUBLIC | ACC_SYNTHETIC | ACC_BRIDGE, "setTranslationKey", now, null, null);
        for (AbstractInsnNode i : List.of(new VarInsnNode(ALOAD, 0), new VarInsnNode(ALOAD, 1), new MethodInsnNode(INVOKEVIRTUAL, "mod/Thing", "setTranslationKey", old, false), new InsnNode(ARETURN))) compilers.instructions.add(i);
        n.methods.add(compilers);
        passes(n, LegacyVersion.V1_10_2);
        assertEquals(List.of("aload 0", "aload 1", "mod/Thing.setTranslationKey" + old), body(n, "setTranslationKey", now).stream().filter(x -> !x.startsWith("cast")).toList());
    }

    @Test
    void thePickupHookLosesTheStack() {
        String old = "(L" + DROP + ";L" + PLAYER + ";L" + STACK + ";)I", now = "(L" + DROP + ";L" + PLAYER + ";)I";
        for (LegacyVersion v : List.of(LegacyVersion.V1_11_2, LegacyVersion.V1_10_2)) {
            List<String> b = call(v, "java/lang/Object", INVOKESTATIC, FACTORY, "onItemPickup", old);
            assertEquals(FACTORY + ".onItemPickup" + now, b.get(b.size() - 1), v.id());
        }
    }

    @Test
    void capturedDropsAreAList() {
        for (LegacyVersion v : TO_1102)
            assertEquals("mod/Thing.captureDrops(Z)L" + LIST + ";", call(v, BLOCK, INVOKEVIRTUAL, "mod/Thing", "captureDrops", "(Z)Ljava/util/List;").get(0), v.id());
    }

    @Test
    void theClickAtAPointLosesTheStack() {
        String old = "(L" + PLAYER + ";L" + VEC + ";L" + STACK + ";L" + HAND + ";)L" + RESULT + ";", now = "(L" + PLAYER + ";L" + VEC + ";L" + HAND + ";)L" + RESULT + ";";
        List<String> b = call(LegacyVersion.V1_10_2, "java/lang/Object", INVOKEVIRTUAL, ENTITY, "applyPlayerInteraction", old);
        assertEquals(ENTITY + ".applyPlayerInteraction" + now, b.get(b.size() - 1));
        ClassNode n = thing(ENTITY, "applyPlayerInteraction", old, new InsnNode(ACONST_NULL), new InsnNode(ARETURN));
        passes(n, LegacyVersion.V1_10_2);
        assertTrue(body(n, "applyPlayerInteraction", now).contains("mod/Thing.applyPlayerInteraction" + old));
    }

    @Test
    void aContainersContentArrivesAsAnArray() {
        String old = "([L" + STACK + ";)V";
        for (LegacyVersion v : TO_1102) {
            ClassNode n = thing(CONTAINER, "putStacksInSlots", old, new VarInsnNode(ALOAD, 0), new VarInsnNode(ALOAD, 1), new MethodInsnNode(INVOKESPECIAL, CONTAINER, "putStacksInSlots", old, false), new InsnNode(RETURN));
            passes(n, v);
            assertEquals(List.of("aload 0", "aload 1", R194 + "listToStacks(Ljava/lang/Object;)Ljava/lang/Object;", "cast [L" + STACK + ";", "mod/Thing.putStacksInSlots" + old), body(n, "setAll", "(Ljava/util/List;)V"), v.id());
            assertEquals(List.of("aload 0", "aload 1", R194 + "superPutStacksInSlots(Ljava/lang/Object;[L" + STACK + ";)V"), body(n, "putStacksInSlots", old), v.id());
        }
    }

    @Test
    void aPlayersClickOnAnEntityWithAStack() {
        String old = "(L" + ENTITY + ";L" + STACK + ";L" + HAND + ";)L" + RESULT + ";", helper = R1102 + "interact(Ljava/lang/Object;" + old.substring(1);
        for (LegacyVersion v : List.of(LegacyVersion.V1_10_2, LegacyVersion.V1_9_4)) {
            for (String owner : List.of(PLAYER, FAKE)) assertEquals(List.of(helper), call(v, "java/lang/Object", INVOKEVIRTUAL, owner, "interact", old), v.id() + owner);
            assertEquals(List.of(helper), call(v, PLAYER, INVOKEVIRTUAL, "mod/Thing", "interact", old), v.id());
        }
        assertEquals(List.of(PLAYER + ".interact" + old), call(LegacyVersion.V1_11_2, "java/lang/Object", INVOKEVIRTUAL, PLAYER, "interact", old));
        ClassNode own = thing(PLAYER, "interact", old, new MethodInsnNode(INVOKEVIRTUAL, "mod/Thing", "interact", old, false), new InsnNode(ARETURN));
        passes(own, LegacyVersion.V1_10_2);
        assertEquals(List.of("mod/Thing.interact" + old), body(own, "interact", old), "the mod's own");
    }

    @Test
    void fieldsThatHadAnotherType() {
        String stacks = "[L" + STACK + ";";
        for (LegacyVersion v : TO_1102) {
            assertEquals(List.of(ELYTRA + ".mcc$renderPlayer1102()L" + RENDER_PLAYER + ";"), read(v, GETFIELD, ELYTRA, "renderPlayer", "L" + RENDER_PLAYER + ";"), v.id());
            assertEquals(List.of(R1102 + "furnaceStacks(L" + FURNACE + ";)" + stacks), read(v, GETFIELD, FURNACE, "furnaceItemStacks", stacks), v.id());
        }
        for (LegacyVersion v : List.of(LegacyVersion.V1_11_2, LegacyVersion.V1_10_2)) {
            assertEquals(List.of(KEY + ".mcc$keybindList1112:Ljava/util/List;"), read(v, GETSTATIC, KEY, "KEYBIND_ARRAY", "Ljava/util/List;"), v.id());
            assertEquals(List.of(KEY + ".KEYBIND_ARRAY:Ljava/util/Map;"), read(v, GETSTATIC, KEY, "KEYBIND_ARRAY", "Ljava/util/Map;"), v.id());
        }
    }

    @Test
    void theNamesOfABlockItemsSubtypesCameFromAFunction() {
        String old = "(L" + BLOCK + ";L" + BLOCK + ";Lcom/google/common/base/Function;)V", now = "(L" + BLOCK + ";L" + BLOCK + ";L" + MULTI + "$Mapper;)V";
        for (LegacyVersion v : TO_1102) {
            List<String> b = call(v, MULTI, INVOKESPECIAL, MULTI, "<init>", old);
            assertEquals(MULTI + ".<init>" + now, b.get(b.size() - 1), v.id());
            assertTrue(b.contains(R1102 + "mapper(Lcom/google/common/base/Function;)L" + MULTI + "$Mapper;"), b.toString());
        }
        assertEquals(List.of(MULTI + ".<init>" + old), call(LegacyVersion.V1_11_2, MULTI, INVOKESPECIAL, MULTI, "<init>", old));
    }

    /** Forge's helper up to 1.11.2 is a class of the shim: found from the name a mod's jar has. */
    @Test
    void theModelHelperOfForgeIsAShimClass() {
        ShimIndex shim = new ShimIndex(Map.of(HELPER, new ClassInfo(HELPER, "java/lang/Object", List.of(), ACC_PUBLIC)));
        LegacyRemapper r = new LegacyRemapper(LegacyVersion.V1_12_2, McpMappings.forVersion(LegacyVersion.V1_12_2), shim, new SynthDemand());
        assertEquals(HELPER, r.map(Type.getObjectType("net/minecraftforge/client/model/ModelProcessingHelper").getInternalName()));
    }

    /** Up to 1.10.2 a slime that got its size was healed; the flag of 1.11 has to say so, in a call and for a mod's own method. */
    @Test
    void aSlimeThatGetsItsSizeIsHealed() {
        for (LegacyVersion v : TO_1102) {
            ClassNode n = thing(SLIME, "run", "(I)V", new VarInsnNode(ALOAD, 0), new VarInsnNode(ILOAD, 1), new MethodInsnNode(INVOKEVIRTUAL, "mod/Thing", "setSlimeSize", "(I)V", false), new InsnNode(RETURN));
            passes(n, v);
            MethodInsnNode call = null;
            for (AbstractInsnNode i : n.methods.stream().filter(m -> m.name.equals("run")).findFirst().orElseThrow().instructions) if (i instanceof MethodInsnNode c) call = c;
            assertEquals("(IZ)V", call.desc, v.id());
            assertEquals(ICONST_1, call.getPrevious().getOpcode(), v.id());
            ClassNode own = thing(SLIME, "setSlimeSize", "(I)V", new InsnNode(RETURN));
            passes(own, v);
            assertTrue(body(own, "setSlimeSize", "(IZ)V").contains("mod/Thing.setSlimeSize(I)V"), v.id());
        }
    }

    /** 1.8.9 had one sound for hopping and landing, by name. */
    @Test
    void aSlimesOneSoundIsBoth() {
        ClassNode n = thing(SLIME, "getJumpSound", "()Ljava/lang/String;", new InsnNode(ACONST_NULL), new InsnNode(ARETURN));
        passes(n, LegacyVersion.V1_8_9);
        String sound = "()L" + S + "util/SoundEvent;";
        assertTrue(body(n, "getJumpSound", sound).contains("mod/Thing.getJumpSound()Ljava/lang/String;"));
        assertTrue(body(n, "getSquishSound", sound).contains("mod/Thing.getJumpSound()Ljava/lang/String;"));
    }
}
