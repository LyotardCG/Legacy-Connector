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

/** 1.5.2's {@code Item.isValidArmor(stack, type)}: a mod's override answers the armour slots, and its calls reach the form that names the wearer. */
class BridgeMethodsArmor152Test implements Opcodes {
    private static final String P = "legacyconnector/v1_7_10/net/minecraft/";
    private static final String ITEM = P + "item/Item", STACK = P + "item/ItemStack", ENTITY = P + "entity/Entity";
    private static final String OLD = "(L" + STACK + ";I)Z", NEW = "(L" + STACK + ";IL" + ENTITY + ";)Z";

    @Test
    void theOldFormIsBridgedBothWays() {
        Map<String, ClassInfo> shim = new HashMap<>();
        for (String c : List.of(ITEM, STACK, ENTITY)) shim.put(c, new ClassInfo(c, "java/lang/Object", List.of(), ACC_PUBLIC));
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
        Hierarchy h = new Hierarchy(new ShimIndex(shim), null, Map.of(), LegacyVersion.V1_5_2);
        ClassNode n = new ClassNode();
        n.version = V1_6;
        n.access = ACC_PUBLIC;
        n.name = "mod/Mask";
        n.superName = ITEM;
        MethodNode m = new MethodNode(ACC_PUBLIC, "isValidArmor", OLD, null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new VarInsnNode(ILOAD, 2));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, ITEM, "isValidArmor", OLD, false));
        m.instructions.add(new InsnNode(IRETURN));
        m.maxLocals = 3;
        m.maxStack = 3;
        n.methods.add(m);
        h.addLocal(ClassInfo.of(n));

        assertEquals(2, BridgeMethods.apply(n, h, LegacyVersion.V1_5_2));
        MethodNode bridge = n.methods.stream().filter(x -> x.name.equals("isValidArmor") && x.desc.equals(NEW)).findFirst().orElse(null);
        assertNotNull(bridge);
        assertEquals(List.of(INVOKEVIRTUAL + OLD), calls(bridge));
        assertEquals(List.of(INVOKESPECIAL + NEW), calls(m));
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c) out.add(c.getOpcode() + c.desc);
        return out;
    }
}
