package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * {@code bus.addGenericListener(filter, handler)} without an event class: Forge read the event type from the handler (typetools), which NeoForge
 * 1.21.1 no longer ships, so the layer fell back to the capability attach event and a handler of another generic event (Forge 40's
 * {@code RegistryEvent.Register<T>}) got attach events and failed on its cast. When the handler is a lambda or method reference made right
 * before the call, the event type is the lambda's instantiated parameter type: the call passes it on ({@code ForgeApi1201.busAddGenericListener}
 * overloads with a trailing {@code Class}). Runs after the Forge call rewrites.
 */
final class GenericListenerType1201 {
    static final String API = "legacyconnector/v1_20_1/ForgeApi1201";
    static final String NAME = "busAddGenericListener";
    private static final String CONSUMER_END = "Ljava/util/function/Consumer;)V";
    private static final String META = "java/lang/invoke/LambdaMetafactory";

    private GenericListenerType1201() {}

    static int apply(ClassNode node) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode call) || call.getOpcode() != Opcodes.INVOKESTATIC || !call.owner.equals(API) || !call.name.equals(NAME)
                        || !call.desc.endsWith(CONSUMER_END)) continue;
                // (bus, filter, [priority, [receiveCancelled,]] handler); the six-argument form already names the event class
                if (Type.getArgumentTypes(call.desc).length > 5) continue;
                AbstractInsnNode prev = call.getPrevious();
                while (prev != null && prev.getOpcode() < 0) prev = prev.getPrevious();
                if (!(prev instanceof InvokeDynamicInsnNode indy) || indy.bsm == null || !indy.bsm.getOwner().equals(META)
                        || indy.bsmArgs.length < 3 || !(indy.bsmArgs[2] instanceof Type instantiated)) continue;
                Type[] args = instantiated.getArgumentTypes();
                if (args.length != 1 || args[0].getSort() != Type.OBJECT || args[0].getInternalName().equals("java/lang/Object")) continue;
                m.instructions.insert(indy, new LdcInsnNode(args[0]));
                call.desc = call.desc.substring(0, call.desc.length() - 2) + "Ljava/lang/Class;)V";
                m.maxStack += 1;
                n++;
            }
        }
        return n;
    }
}
