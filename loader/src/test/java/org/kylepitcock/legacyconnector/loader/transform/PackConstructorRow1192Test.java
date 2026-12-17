package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** 1.18.2 / 1.19.2's {@code new Pack(...)} with ten arguments (removed in 1.19.3) goes to {@code Packs1192.newPack}. */
class PackConstructorRow1192Test implements Opcodes {
    private static final String PACK = "net/minecraft/server/packs/repository/Pack";
    private static final String DESC = "(Ljava/lang/String;ZLjava/util/function/Supplier;Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/Component;"
            + "Lnet/minecraft/server/packs/repository/PackCompatibility;Lnet/minecraft/server/packs/repository/Pack$Position;ZLnet/minecraft/server/packs/repository/PackSource;Z)V";

    @Test
    void theTenArgumentConstructorGoesToTheHelper() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/DynamicPack";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "make", "()L" + PACK + ";", null, null);
        m.instructions.add(new TypeInsnNode(NEW, PACK));
        m.instructions.add(new InsnNode(DUP));
        for (Type t : Type.getArgumentTypes(DESC)) m.instructions.add(new InsnNode(t.getSort() == Type.BOOLEAN ? ICONST_0 : ACONST_NULL));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, PACK, "<init>", DESC, false));
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource("1.19.2"));
        MethodInsnNode call = null;
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c) call = c;
        assertEquals("org/kylepitcock/legacyconnector/v1_19_2/migrate/Packs1192.newPack", call.owner + "." + call.name);
        assertEquals(INVOKESTATIC, call.getOpcode());
        for (AbstractInsnNode i : m.instructions) assertEquals(false, i.getOpcode() == NEW, "NEW/DUP dropped");
    }
}
