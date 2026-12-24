package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Forge's {@code IForgeRegistryEntry.getRegistryType()} row is keyed on Object (the interface is erased to it); a mod's own interface method of that name
 * (Registrate's {@code Builder.getRegistryType()}, abstract) is the mod's, not an entry's: its call stays. A plain entry's call still reaches the helper.
 */
class RegistryTypeRow1182Test implements Opcodes {
    private static final String DESC = "()Ljava/lang/Class;";

    private static ClassNode type(String name, int access) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = access;
        n.name = name;
        n.superName = "java/lang/Object";
        return n;
    }

    private static MethodInsnNode callIn(ClassNode n, int opcode, String owner, boolean itf) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "type", "(L" + owner + ";)Ljava/lang/Class;", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new MethodInsnNode(opcode, owner, "getRegistryType", DESC, itf));
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        return (MethodInsnNode) m.instructions.get(1);
    }

    @Test
    void aModsOwnAbstractMethodKeepsItsCall() {
        ClassNode builder = type("test/registrate/Builder", ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT);
        builder.methods.add(new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "getRegistryType", DESC, null, null));
        ClassNode user = type("test/registrate/User", ACC_PUBLIC);
        callIn(user, INVOKEINTERFACE, builder.name, true);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(builder);
        h.add(user);
        Mc1201Migration.apply(user, h, Mc1201Tables.forSource("1.18.2"));
        MethodInsnNode call = (MethodInsnNode) user.methods.get(0).instructions.get(1);
        assertEquals("test/registrate/Builder.getRegistryType" + DESC, call.owner + "." + call.name + call.desc);
    }

    @Test
    void anEntrysCallStillReachesTheHelper() {
        ClassNode entry = type("test/registrate/Entry", ACC_PUBLIC);
        ClassNode user = type("test/registrate/User2", ACC_PUBLIC);
        callIn(user, INVOKEVIRTUAL, entry.name, false);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(entry);
        h.add(user);
        Mc1201Migration.apply(user, h, Mc1201Tables.forSource("1.18.2"));
        MethodInsnNode call = null;
        for (var i : user.methods.get(0).instructions) if (i instanceof MethodInsnNode c) call = c;
        assertEquals("org/kylepitcock/legacyconnector/v1_18_2/migrate/RegistryNames1182.getRegistryType(Ljava/lang/Object;)Ljava/lang/Class;",
                call.owner + "." + call.name + call.desc);
    }
}
