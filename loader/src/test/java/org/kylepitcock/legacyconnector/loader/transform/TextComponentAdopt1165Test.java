package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Issue 659 (Ripples of the Past): a 1.16.5 mod class implementing {@code IFormattableTextComponent} (Mojang: {@code MutableComponent}, an interface until
 * 1.19) directly. It must extend the layer's adapter, or its {@code copy()} returning itself as a {@code MutableComponent} fails to verify.
 */
class TextComponentAdopt1165Test implements Opcodes {
    private static final String MUTABLE = "net/minecraft/network/chat/MutableComponent";
    private static final String ADAPTER = "org/kylepitcock/legacyconnector/v1_18_2/migrate/LegacyMutableComponent1182";

    @Test
    void aClassImplementingTheOldMutableComponentInterfaceExtendsTheAdapter() {
        assertEquals(ADAPTER, StageInterfaces.adaptersOf("1.16.5").get(MUTABLE));
        ClassNode node = new ClassNode();
        node.version = V1_8;
        node.access = ACC_PUBLIC;
        node.name = "mod/TextWrapper";
        node.superName = "java/lang/Object";
        node.interfaces = new ArrayList<>(List.of(MUTABLE));
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", "()V", null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
        init.instructions.add(new InsnNode(RETURN));
        node.methods.add(init);
        MethodNode style = new MethodNode(ACC_PUBLIC, "style", "()V", null, null);
        style.instructions.add(new VarInsnNode(ALOAD, 0));
        style.instructions.add(new MethodInsnNode(INVOKEINTERFACE, MUTABLE, "getSiblings", "()Ljava/util/List;", true));
        style.instructions.add(new InsnNode(POP));
        style.instructions.add(new InsnNode(RETURN));
        node.methods.add(style);

        StageInterfaces.apply(node, "1.16.5");

        assertEquals(ADAPTER, node.superName);
        assertFalse(node.interfaces.contains(MUTABLE));
        assertEquals(ADAPTER, ((MethodInsnNode) init.instructions.get(1)).owner, "super() goes to the adapter");
        MethodInsnNode call = (MethodInsnNode) style.instructions.get(1);
        assertEquals(INVOKEVIRTUAL, call.getOpcode(), "calls on the old interface are virtual calls on the class now");
        assertFalse(call.itf);
    }
}
