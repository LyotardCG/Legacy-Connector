package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Legacy code serializing an object with Gson (a stack tag included) goes through the helper that hands Gson a stack tag view as a plain tag. */
class GsonTagRows1201Test implements Opcodes {
    private static final String HELPER = "org/kylepitcock/legacyconnector/v1_20_1/migrate/GsonTags1201";

    private static MethodInsnNode migrate(String owner, String name, String desc, boolean itf) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/Adapter";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC, "run", "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new VarInsnNode(ALOAD, 2));
        m.instructions.add(new MethodInsnNode(itf ? INVOKEINTERFACE : INVOKEVIRTUAL, owner, name, desc, itf));
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.get());
        MethodInsnNode call = (MethodInsnNode) m.instructions.getLast().getPrevious();
        return call;
    }

    @Test
    void contextSerializeGoesToTheHelper() {
        MethodInsnNode call = migrate("com/google/gson/JsonSerializationContext", "serialize", "(Ljava/lang/Object;)Lcom/google/gson/JsonElement;", true);
        assertEquals(INVOKESTATIC, call.getOpcode());
        assertEquals(HELPER + ".serialize(Lcom/google/gson/JsonSerializationContext;Ljava/lang/Object;)Lcom/google/gson/JsonElement;",
                call.owner + "." + call.name + call.desc);
    }

    @Test
    void gsonToJsonTreeGoesToTheHelper() {
        MethodInsnNode call = migrate("com/google/gson/Gson", "toJsonTree", "(Ljava/lang/Object;)Lcom/google/gson/JsonElement;", false);
        assertEquals(HELPER + ".toJsonTree(Lcom/google/gson/Gson;Ljava/lang/Object;)Lcom/google/gson/JsonElement;", call.owner + "." + call.name + call.desc);
    }
}
