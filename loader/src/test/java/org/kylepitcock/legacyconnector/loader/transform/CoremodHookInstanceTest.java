package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** Instance hooks: a singleton getter then a call on what it returns; a static hook that returns an event (then asked isCanceled) is the hook. */
class CoremodHookInstanceTest {
    private static final String OWNER = "net/minecraft/util/FoodStats";

    private static ClassNode withTick(boolean patched, String staticDesc, String virtualOwner, String virtualName) {
        ClassNode n = new ClassNode();
        n.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, OWNER, null, "java/lang/Object", null);
        MethodNode m = (MethodNode) n.visitMethod(Opcodes.ACC_PUBLIC, "func_75118_a", "()V", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitInsn(Opcodes.POP);
        if (patched) {
            if (staticDesc.startsWith("(F)")) m.visitLdcInsn(1.0F);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, "mod/Hooks", staticDesc.startsWith("(F)") ? "fireEvent" : "get", staticDesc, false);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, virtualOwner, virtualName, "()Z", false);
            m.visitInsn(Opcodes.POP);
        }
        m.visitInsn(Opcodes.RETURN);
        m.visitEnd();
        return n;
    }

    @Test
    void singletonGetterThenAMethodIsAnInstanceHook() {
        List<CoremodHookDiscovery.Hook> hooks = CoremodHookDiscovery.hooks(withTick(false, "", "", ""),
                withTick(true, "()Lmod/Hooks;", "mod/Hooks", "allowed"));
        assertEquals(1, hooks.size(), hooks.toString());
        assertEquals("allowed", hooks.getFirst().name());
        assertEquals(CoremodHookDiscovery.INSTANCE + "mod/Hooks.get()Lmod/Hooks;", hooks.getFirst().combineOp());
    }

    @Test
    void aStaticHookWithArgumentsThatReturnsItsEventIsTheHook() {
        List<CoremodHookDiscovery.Hook> hooks = CoremodHookDiscovery.hooks(withTick(false, "", "", ""),
                withTick(true, "(F)Lmod/Event;", "mod/Event", "isCanceled"));
        assertEquals(1, hooks.size(), hooks.toString());
        assertEquals("mod/Hooks", hooks.getFirst().owner());
        assertEquals("fireEvent", hooks.getFirst().name());
    }
}
