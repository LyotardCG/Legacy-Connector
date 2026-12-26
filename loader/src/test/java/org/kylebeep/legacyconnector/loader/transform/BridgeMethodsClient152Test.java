package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Client overrides of 1.5.2 (and NEI's lists up to 1.6.2) the shim asks in another shape: the override answers it, its super call reaches it. */
class BridgeMethodsClient152Test implements Opcodes {
    private static final String P = "legacyconnector/v1_7_10/", GLOBAL = P + "net/minecraft/client/renderer/RenderGlobal", RENDER = P + "net/minecraft/client/renderer/entity/RenderPlayer",
            SLOT = P + "net/minecraft/inventory/Slot", PLAYER = P + "net/minecraft/entity/player/EntityPlayer", CLIENT = P + "net/minecraft/client/entity/AbstractClientPlayer",
            HIT = P + "net/minecraft/util/MovingObjectPosition", STACK = P + "net/minecraft/item/ItemStack", LOCATION = P + "net/minecraft/util/ResourceLocation",
            CACHED = P + "codechicken/nei/recipe/TemplateRecipeHandler$CachedRecipe", HELPERS = "org/kylebeep/legacyconnector/v1_6_4/bridge/Redirects147";

    private final Object[] before = new Object[2];

    /**
     * NEI's API goes to the shim because a bridge serves it, and which bridges are active is static state of {@link LegacyVersion}: without this the class passed
     * only in a run where another one had left them set.
     */
    @BeforeEach
    void neiIsBridged() throws Exception {
        before[0] = roots("bridgedRoots").get(null);
        before[1] = roots("hostedRoots").get(null);
        LegacyVersion.setBridgedRoots(List.of("codechicken/nei/"));
    }

    @AfterEach
    void bridgesAsBefore() throws Exception {
        roots("bridgedRoots").set(null, before[0]);
        roots("hostedRoots").set(null, before[1]);
    }

    private static java.lang.reflect.Field roots(String name) throws Exception {
        var field = LegacyVersion.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static int apply(ClassNode n, LegacyVersion version) {
        Map<String, ClassInfo> shim = new HashMap<>();
        for (String c : List.of(GLOBAL, RENDER, SLOT, PLAYER, HIT, STACK, LOCATION, CACHED)) shim.put(c, new ClassInfo(c, "java/lang/Object", List.of(), ACC_PUBLIC));
        shim.put(CLIENT, new ClassInfo(CLIENT, PLAYER, List.of(), ACC_PUBLIC));
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
        Hierarchy h = new Hierarchy(new ShimIndex(shim), null, Map.of(), version);
        h.addLocal(ClassInfo.of(n));
        return BridgeMethods.apply(n, h, version);
    }

    /** {@code class mod/Thing extends superName} with one method that passes its own arguments to {@code owner.name desc} and returns the answer. */
    private static ClassNode passing(String superName, String declared, String desc, int op, String owner, String name) {
        ClassNode n = new ClassNode();
        n.version = V1_6;
        n.access = ACC_PUBLIC;
        n.name = "mod/Thing";
        n.superName = superName;
        MethodNode m = new MethodNode(ACC_PUBLIC, declared, desc, null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        int slot = 1;
        for (Type t : Type.getArgumentTypes(desc)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(ILOAD), slot));
            slot += t.getSize();
        }
        m.maxLocals = slot;
        m.maxStack = slot;
        m.instructions.add(new MethodInsnNode(op, owner, name, desc, false));
        m.instructions.add(new InsnNode(Type.getReturnType(desc).getOpcode(IRETURN)));
        n.methods.add(m);
        return n;
    }

    private static List<String> body(ClassNode n, String name, String desc) {
        MethodNode m = n.methods.stream().filter(x -> x.name.equals(name) && x.desc.equals(desc)).findFirst().orElseThrow(() -> new AssertionError(name + desc + " in " + n.methods.stream().map(x -> x.name + x.desc).toList()));
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) {
            if (i instanceof MethodInsnNode c) out.add(c.getOpcode() + " " + c.owner + "." + c.name + c.desc);
            else if (i instanceof TypeInsnNode t) out.add("cast " + t.desc);
            else if (i.getOpcode() == ACONST_NULL) out.add("null");
        }
        return out;
    }

    @Test
    void theSelectionBoxWasHandedTheHeldStack() {
        String old = "(L" + PLAYER + ";L" + HIT + ";IL" + STACK + ";F)V", now = "(L" + PLAYER + ";L" + HIT + ";IF)V";
        ClassNode n = passing(GLOBAL, "drawSelectionBox", old, INVOKESPECIAL, GLOBAL, "drawSelectionBox");
        assertEquals(2, apply(n, LegacyVersion.V1_5_2));
        assertEquals(List.of("183 " + GLOBAL + ".drawSelectionBox" + now), body(n, "drawSelectionBox", old));
        List<String> bridge = body(n, "drawSelectionBox", now);
        assertTrue(bridge.contains("null"), bridge.toString());
        assertTrue(bridge.contains("182 mod/Thing.drawSelectionBox" + old), bridge.toString());
        assertEquals(0, apply(passing(GLOBAL, "drawSelectionBox", old, INVOKESPECIAL, GLOBAL, "drawSelectionBox"), LegacyVersion.V1_6_4));
    }

    @Test
    void thePlayerRendererTookAnyPlayer() {
        String old = "(L" + PLAYER + ";IF)I", now = "(L" + CLIENT + ";IF)I";
        ClassNode n = passing(RENDER, "draw", old, INVOKEVIRTUAL, "mod/Thing", "setArmorModel");
        assertEquals(1, apply(n, LegacyVersion.V1_5_2));
        assertEquals(List.of("cast " + CLIENT, "182 mod/Thing.shouldRenderPass" + now), body(n, "draw", old));
        assertEquals(0, apply(passing(RENDER, "draw", old, INVOKEVIRTUAL, "mod/Thing", "setArmorModel"), LegacyVersion.V1_6_4));
    }

    @Test
    void aSlotNamedItsSheetByAPath() {
        String old = "()Ljava/lang/String;", now = "()L" + LOCATION + ";", value = "(Ljava/lang/Object;)Ljava/lang/Object;";
        ClassNode n = passing(SLOT, "getBackgroundIconTexture", old, INVOKESPECIAL, SLOT, "getBackgroundIconTexture");
        assertEquals(2, apply(n, LegacyVersion.V1_5_2));
        assertEquals(List.of("183 " + SLOT + ".getBackgroundIconTexture" + now, "184 " + HELPERS + ".sheetPath" + value, "cast java/lang/String"), body(n, "getBackgroundIconTexture", old));
        assertEquals(List.of("182 mod/Thing.getBackgroundIconTexture" + old, "184 " + HELPERS + ".sheetLocation" + value, "cast " + LOCATION), body(n, "getBackgroundIconTexture", now));
        assertEquals(0, apply(passing(SLOT, "getBackgroundIconTexture", old, INVOKESPECIAL, SLOT, "getBackgroundIconTexture"), LegacyVersion.V1_6_4));
    }

    /** NEI's API returned ArrayList up to its builds for 1.6.2. */
    @Test
    void theRecipeListsOfTheFirst16Builds() {
        String old = "(ILjava/util/ArrayList;)Ljava/util/ArrayList;";
        ClassNode n = passing(CACHED, "draw", old, INVOKEVIRTUAL, "mod/Thing", "getCycledIngredients");
        assertEquals(1, apply(n, LegacyVersion.V1_6_4));
        assertEquals(List.of("182 mod/Thing.getCycledIngredients(ILjava/util/List;)Ljava/util/List;", "cast java/util/ArrayList"), body(n, "draw", old));
    }
}
