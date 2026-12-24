package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A coremod that calls a method on its own handler object ({@code Handler.get().start(from, to)}) has that method as its hook, with the getter in the op,
 * also when the diff splits the edit at an instruction of the method it kept between the getter and the call.
 */
class InstanceHookDiscoveryTest {
    private static final String WORLD = "net/minecraft/world/World";
    private static final String DESC = "(Ljava/lang/Object;Ljava/lang/Object;)V";

    private static ClassNode world(InsnList body) {
        ClassNode c = new ClassNode();
        c.name = WORLD;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "func_1", DESC, null, null);
        m.instructions = body;
        c.methods.add(m);
        return c;
    }

    private static InsnList vanilla() {
        InsnList l = new InsnList();
        l.add(new VarInsnNode(Opcodes.ALOAD, 1));
        l.add(new InsnNode(Opcodes.POP));
        l.add(new InsnNode(Opcodes.RETURN));
        return l;
    }

    /** The patched body: the handler call at the head, the getter and the first argument load before the method's own {@code aload 1}. */
    private static InsnList patched(String getterReturn, boolean call) {
        InsnList l = new InsnList();
        l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "mod/Handler", "get", "()" + getterReturn, false));
        if (call) {
            l.add(new VarInsnNode(Opcodes.ALOAD, 1));
            l.add(new VarInsnNode(Opcodes.ALOAD, 2));
            l.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "mod/Handler", "start", "(Ljava/lang/Object;Ljava/lang/Object;)V", false));
        } else {
            l.add(new InsnNode(Opcodes.POP));
        }
        l.add(new VarInsnNode(Opcodes.ALOAD, 1));
        l.add(new InsnNode(Opcodes.POP));
        l.add(new InsnNode(Opcodes.RETURN));
        return l;
    }

    @Test
    void theMethodCalledOnTheHandlerIsTheHook() {
        List<CoremodHookDiscovery.Hook> hooks = CoremodHookDiscovery.hooks(world(vanilla()), world(patched("Lmod/Handler;", true)));
        assertEquals(1, hooks.size(), hooks.toString());
        CoremodHookDiscovery.Hook h = hooks.getFirst();
        assertEquals("mod/Handler", h.owner());
        assertEquals("start", h.name());
        assertEquals("(Ljava/lang/Object;Ljava/lang/Object;)V", h.desc());
        assertEquals(CoremodHookDiscovery.INSTANCE + "mod/Handler.get()Lmod/Handler;", h.combineOp());
    }

    @Test
    void aGetterWithNothingCalledOnItStaysTheHook() {
        List<CoremodHookDiscovery.Hook> hooks = CoremodHookDiscovery.hooks(world(vanilla()), world(patched("Lmod/Handler;", false)));
        assertEquals(1, hooks.size(), hooks.toString());
        assertEquals("get", hooks.getFirst().name());
        assertEquals("", hooks.getFirst().combineOp());
    }

    @Test
    void aStaticHookAnsweringAGameObjectStaysTheHook() {
        // a hook that answers a value of the game (a list) is a static hook even when the game's own method is called on the answer
        List<CoremodHookDiscovery.Hook> hooks = CoremodHookDiscovery.hooks(world(vanilla()), world(patched("Ljava/util/List;", false)));
        assertEquals("get", hooks.getFirst().name());
        assertEquals("mod/Handler", hooks.getFirst().owner());
    }
}
