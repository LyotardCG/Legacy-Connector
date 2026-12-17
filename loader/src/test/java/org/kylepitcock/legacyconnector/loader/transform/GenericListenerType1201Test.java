package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** addGenericListener(filter, this::onRegister): the handler's event type is passed on (NeoForge 1.21.1 has no typetools to read it). */
class GenericListenerType1201Test implements Opcodes {
    private static final String REGISTER = "legacyconnector/v1_20_1/net/minecraftforge/event/RegistryEvent$Register";
    private static final Handle META = new Handle(H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
            "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false);

    private static ClassNode withCall(String callDesc) {
        ClassNode n = new ClassNode();
        n.name = "test/ModMain";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "init", "(Lnet/neoforged/bus/api/IEventBus;)V", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new LdcInsnNode(Type.getObjectType("net/minecraft/world/item/Item")));
        m.instructions.add(new InvokeDynamicInsnNode("accept", "()Ljava/util/function/Consumer;", META, Type.getType("(Ljava/lang/Object;)V"),
                new Handle(H_INVOKESTATIC, "test/ModMain", "onRegister", "(L" + REGISTER + ";)V", false), Type.getType("(L" + REGISTER + ";)V")));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, GenericListenerType1201.API, GenericListenerType1201.NAME, callDesc, false));
        m.instructions.add(new InsnNode(RETURN));
        m.maxStack = 3;
        n.methods.add(m);
        return n;
    }

    @Test
    void theLambdasEventTypeIsPassedOn() {
        ClassNode n = withCall("(Lnet/neoforged/bus/api/IEventBus;Ljava/lang/Class;Ljava/util/function/Consumer;)V");
        assertEquals(1, GenericListenerType1201.apply(n));
        MethodNode m = n.methods.get(0);
        MethodInsnNode call = null;
        LdcInsnNode type = null;
        for (var i : m.instructions) {
            if (i instanceof MethodInsnNode c) call = c;
            if (i instanceof LdcInsnNode l && l.cst instanceof Type t && t.getInternalName().equals(REGISTER)) type = l;
        }
        assertTrue(type != null && type.getPrevious() instanceof InvokeDynamicInsnNode);
        assertEquals("(Lnet/neoforged/bus/api/IEventBus;Ljava/lang/Class;Ljava/util/function/Consumer;Ljava/lang/Class;)V", call.desc);
    }

    @Test
    void theFormNamingTheEventClassStays() {
        ClassNode n = withCall("(Lnet/neoforged/bus/api/IEventBus;Ljava/lang/Class;Lnet/neoforged/bus/api/EventPriority;ZLjava/lang/Class;Ljava/util/function/Consumer;)V");
        assertEquals(0, GenericListenerType1201.apply(n));
    }
}
