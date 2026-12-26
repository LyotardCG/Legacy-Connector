package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

/** Forge 1.5.2's damage hooks each asked a deprecated twin: a mod that overrides the twin answers the hook, a call of the twin stays one. */
class BridgeMethodsDamage152Test implements Opcodes {
    private static final String P = "legacyconnector/v1_7_10/net/minecraft/item/", ITEM = P + "Item", STACK = "L" + P + "ItemStack;";
    private static final String[][] TWINS = {{"getItemDamageFromStack", "getDamage", "(" + STACK + ")I"}, {"getItemDamageFromStackForDisplay", "getDisplayDamage", "(" + STACK + ")I"},
            {"getItemMaxDamageFromStack", "getMaxDamage", "(" + STACK + ")I"}, {"isItemStackDamaged", "isDamaged", "(" + STACK + ")Z"}, {"setItemDamageForStack", "setDamage", "(" + STACK + "I)V"}};

    private static Hierarchy hierarchy(LegacyVersion version) {
        Map<String, ClassInfo> shim = new HashMap<>();
        for (String c : List.of(ITEM, P + "ItemStack")) shim.put(c, new ClassInfo(c, "java/lang/Object", List.of(), ACC_PUBLIC));
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
        return new Hierarchy(new ShimIndex(shim), null, Map.of(), version);
    }

    private static ClassNode tool(String desc, String... names) {
        ClassNode n = new ClassNode();
        n.version = V1_6;
        n.access = ACC_PUBLIC;
        n.name = "mod/Tool";
        n.superName = ITEM;
        for (String name : names) {
            MethodNode m = new MethodNode(ACC_PUBLIC, name, desc, null, null);
            if (Type.getReturnType(desc) == Type.VOID_TYPE) m.instructions.add(new InsnNode(RETURN));
            else {
                m.instructions.add(new InsnNode(ICONST_1));
                m.instructions.add(new InsnNode(IRETURN));
            }
            n.methods.add(m);
        }
        return n;
    }

    private static int apply(ClassNode n, LegacyVersion version) {
        Hierarchy h = hierarchy(version);
        h.addLocal(ClassInfo.of(n));
        return BridgeMethods.apply(n, h, version);
    }

    @Test
    void anOverrideOfATwinAnswersTheHook() {
        for (String[] t : TWINS) {
            ClassNode n = tool(t[2], t[0]);
            assertEquals(1, apply(n, LegacyVersion.V1_5_2), t[0]);
            MethodNode bridge = n.methods.stream().filter(m -> m.name.equals(t[1]) && m.desc.equals(t[2])).findFirst().orElse(null);
            assertNotNull(bridge, t[1]);
            String called = null;
            for (AbstractInsnNode i : bridge.instructions) if (i instanceof MethodInsnNode c) called = c.owner + "." + c.name + c.desc;
            assertEquals("mod/Tool." + t[0] + t[2], called);
            assertEquals(0, apply(tool(t[2], t[0], t[1]), LegacyVersion.V1_5_2), "the mod's own hook stays");
            assertEquals(0, apply(tool(t[2], t[0]), LegacyVersion.V1_6_4), "1.6.4 never asked the twin");
        }
    }

    @Test
    void aCallOfATwinStays() {
        ClassNode n = tool("()V", "use");
        MethodInsnNode call = new MethodInsnNode(INVOKEVIRTUAL, ITEM, "getItemDamageFromStack", "(" + STACK + ")I", false);
        n.methods.get(0).instructions.insert(call);
        assertEquals(0, apply(n, LegacyVersion.V1_5_2));
        assertEquals("getItemDamageFromStack", call.name);
    }
}
