package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** {@link HostSuperRebase1201}: a class that extends a NeoForge-only-constructed class as a mere base moves onto the ancestor. */
class HostSuperRebase1201Test {
    private static final String HOST = "net/neoforged/neoforge/registries/NewRegistryEvent";
    private static final String EVENT = "net/neoforged/bus/api/Event";

    private static ClassNode subclass(boolean usesHost) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = "mod/Serializer";
        n.superName = HOST;
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, HOST, "<init>", "()V", false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        n.methods.add(init);
        if (usesHost) {
            MethodNode use = new MethodNode(Opcodes.ACC_PUBLIC, "use", "()V", null, null);
            use.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            use.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, HOST, "create", "(Lnet/neoforged/neoforge/registries/RegistryBuilder;)Lnet/minecraft/core/Registry;", false));
            use.instructions.add(new InsnNode(Opcodes.POP));
            use.instructions.add(new InsnNode(Opcodes.RETURN));
            n.methods.add(use);
        }
        return n;
    }

    @Test
    void aClassUsingOnlyTheConstructorMovesOntoTheAncestor() {
        ClassNode n = subclass(false);
        assertEquals(1, HostSuperRebase1201.apply(List.of(n)));
        assertEquals(EVENT, n.superName);
        MethodInsnNode sup = (MethodInsnNode) n.methods.get(0).instructions.get(1);
        assertEquals(EVENT, sup.owner);
    }

    @Test
    void aClassUsingTheHostClassStays() {
        ClassNode n = subclass(true);
        assertEquals(0, HostSuperRebase1201.apply(List.of(n)));
        assertEquals(HOST, n.superName);
    }
}
