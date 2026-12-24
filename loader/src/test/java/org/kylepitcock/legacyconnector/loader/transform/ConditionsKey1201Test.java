package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.objectweb.asm.Opcodes.*;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** 1.20.1 code reading a data JSON's "conditions" also finds the converted data's neoforge:conditions. */
class ConditionsKey1201Test {
    private static int helperCalls(MethodNode m) {
        int n = 0;
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof MethodInsnNode c && c.owner.equals(ConditionsKey1201.HELPER) && c.name.equals("conditionsKey")) n++;
        }
        return n;
    }

    private static MethodNode read(String key, MethodInsnNode call) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "read", "(Lcom/google/gson/JsonObject;)Ljava/lang/Object;", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new LdcInsnNode(key));
        m.instructions.add(call);
        m.instructions.add(new InsnNode(ARETURN));
        return m;
    }

    @Test
    void objectReadsOfTheConditionsKeyChooseTheKeyAtRunTime() {
        ClassNode c = new ClassNode();
        c.name = "test/Reader";
        MethodNode get = read("conditions", new MethodInsnNode(INVOKEVIRTUAL, "com/google/gson/JsonObject", "get", "(Ljava/lang/String;)Lcom/google/gson/JsonElement;", false));
        MethodNode helper = read("conditions", new MethodInsnNode(INVOKESTATIC, "net/minecraft/util/GsonHelper", "getAsJsonArray",
                "(Lcom/google/gson/JsonObject;Ljava/lang/String;)Lcom/google/gson/JsonArray;", false));
        MethodNode other = read("result", new MethodInsnNode(INVOKEVIRTUAL, "com/google/gson/JsonObject", "get", "(Ljava/lang/String;)Lcom/google/gson/JsonElement;", false));
        MethodNode notJson = read("conditions", new MethodInsnNode(INVOKEVIRTUAL, "java/util/Map", "get", "(Ljava/lang/Object;)Ljava/lang/Object;", false));
        c.methods.add(get);
        c.methods.add(helper);
        c.methods.add(other);
        c.methods.add(notJson);
        assertEquals(2, ConditionsKey1201.apply(c));
        assertEquals(1, helperCalls(get));
        assertEquals(1, helperCalls(helper));
        assertEquals(0, helperCalls(other));
        assertEquals(0, helperCalls(notJson));
    }
}
