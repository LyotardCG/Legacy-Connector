package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.kylepitcock.legacyconnector.loader.shim.ClassInfo;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** The empty-stack rule of 1.10.2 jars: null inside the mod, EMPTY inside the shim, converted where they meet. */
class Forward1102Test {
    private static final String P12 = "legacyconnector/v1_12_2/net/minecraft/";
    private static final String STACK = P12 + "item/ItemStack";
    private static final String INV = P12 + "inventory/IInventory";
    private static final String SD = "L" + STACK + ";";
    private static final String HELPERS = "org/kylepitcock/legacyconnector/v1_10_2/bridge/Redirects1102";

    private static Hierarchy hierarchy() {
        Map<String, ClassInfo> shim = new HashMap<>();
        ClassInfo inv = new ClassInfo(INV, "java/lang/Object", List.of(), ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT);
        inv.methods.put("getStackInSlot(I)" + SD, ACC_PUBLIC | ACC_ABSTRACT);
        inv.methods.put("setInventorySlotContents(I" + SD + ")V", ACC_PUBLIC | ACC_ABSTRACT);
        ClassInfo stack = new ClassInfo(STACK, "java/lang/Object", List.of(), ACC_PUBLIC);
        stack.methods.put("copy()" + SD, ACC_PUBLIC);
        for (ClassInfo c : List.of(new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC), inv, stack)) shim.put(c.name, c);
        return new Hierarchy(new ShimIndex(shim), null, Map.of(), LegacyVersion.V1_12_2);
    }

    private static int helperCalls(MethodNode m, String name) {
        int n = 0;
        for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            if (i instanceof MethodInsnNode c && c.owner.equals(HELPERS) && c.name.equals(name)) n++;
        }
        return n;
    }

    @Test
    void anOverrideOfAShimMethodConvertsItsStackParametersAndResult() {
        Hierarchy h = hierarchy();
        ClassNode tile = new ClassNode();
        tile.version = V1_8;
        tile.access = ACC_PUBLIC;
        tile.name = "mod/Tile";
        tile.superName = "java/lang/Object";
        tile.interfaces.add(INV);
        MethodNode get = new MethodNode(ACC_PUBLIC, "getStackInSlot", "(I)" + SD, null, null);
        get.instructions.add(new InsnNode(ACONST_NULL));
        get.instructions.add(new InsnNode(ARETURN));
        get.maxStack = 1;
        get.maxLocals = 2;
        MethodNode set = new MethodNode(ACC_PUBLIC, "setInventorySlotContents", "(I" + SD + ")V", null, null);
        set.instructions.add(new InsnNode(RETURN));
        set.maxStack = 0;
        set.maxLocals = 3;
        MethodNode own = new MethodNode(ACC_PUBLIC, "helper", "()" + SD, null, null);   // not an override: keeps returning null
        own.instructions.add(new InsnNode(ACONST_NULL));
        own.instructions.add(new InsnNode(ARETURN));
        own.maxStack = 1;
        own.maxLocals = 1;
        tile.methods.addAll(List.of(get, set, own));
        h.addLocal(ClassInfo.of(tile));
        assertTrue(Forward1102.apply(tile, h, LegacyVersion.V1_10_2) >= 2);
        assertEquals(1, helperCalls(get, "in"), "the result of getStackInSlot: null becomes EMPTY");
        assertEquals(1, helperCalls(set, "out"), "the stack parameter of setInventorySlotContents: EMPTY becomes null");
        assertEquals(0, helperCalls(own, "in"));
    }

    @Test
    void callsIntoTheShimConvertArgumentsAndResults() {
        Hierarchy h = hierarchy();
        ClassNode user = new ClassNode();
        user.version = V1_8;
        user.access = ACC_PUBLIC;
        user.name = "mod/User";
        user.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "run", "(L" + INV + ";" + SD + ")" + SD, null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new InsnNode(ICONST_0));
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new MethodInsnNode(INVOKEINTERFACE, INV, "setInventorySlotContents", "(I" + SD + ")V", true));
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new InsnNode(ICONST_0));
        m.instructions.add(new MethodInsnNode(INVOKEINTERFACE, INV, "getStackInSlot", "(I)" + SD, true));
        m.instructions.add(new InsnNode(ARETURN));
        m.maxStack = 3;
        m.maxLocals = 2;
        user.methods.add(m);
        h.addLocal(ClassInfo.of(user));
        assertEquals(2, Forward1102.apply(user, h, LegacyVersion.V1_10_2));
        assertEquals(1, helperCalls(m, "in"));
        assertEquals(1, helperCalls(m, "out"));
        assertEquals(0, Forward1102.apply(user, h, LegacyVersion.V1_11_2), "only 1.10.2 jars follow the rule");
    }
}
