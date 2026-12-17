package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A 1.18.2 / 1.19.2 pack class names its pack with {@code getName()}; 1.20 renamed it {@code packId()}. Without the bridge 1.21.1's default
 * {@code packId()} asks {@code location()}, which the layer answers from {@code packId()}: a loop.
 */
class PackIdBridge1192Test implements Opcodes {
    @Test
    void aPackClassWithGetNameGetsPackId() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = "test/DynamicPack";
        n.superName = "java/lang/Object";
        n.interfaces.add("net/minecraft/server/packs/PackResources");
        MethodNode m = new MethodNode(ACC_PUBLIC, "getName", "()Ljava/lang/String;", null, null);
        m.instructions.add(new LdcInsnNode("dynamic"));
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource("1.19.2"));
        assertTrue(n.methods.stream().anyMatch(x -> x.name.equals("packId") && x.desc.equals("()Ljava/lang/String;")));
    }
}
