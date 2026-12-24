package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A hook a transformer put right after a call in a method's body starts with {@code aload 0}, as the instruction after the insertion does: the
 * diff matched the two and keyed the hook {@code after:aload 0}, which names the method's head. Its key now names the call it follows; a hook that
 * really is at the head keeps its key.
 */
class CanonicalHookAnchorTest {
    private static final String MODEL = "net/minecraft/client/model/ModelBiped";
    private static final String POSE = MODEL + ".func_78087_a(FFFFFFLnet/minecraft/entity/Entity;)V";
    private static final String RENDER = MODEL + ".func_78088_a(Lnet/minecraft/entity/Entity;FFFFFF)V";

    /** ModelBiped.render's start: pose the model, then read a field of it. */
    private static InsnList body() {
        InsnList l = new InsnList();
        l.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (int i = 2; i <= 7; i++) l.add(new VarInsnNode(Opcodes.FLOAD, i));
        l.add(new VarInsnNode(Opcodes.ALOAD, 1));
        l.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, MODEL, "func_78087_a", "(FFFFFFLnet/minecraft/entity/Entity;)V", false));
        l.add(new VarInsnNode(Opcodes.ALOAD, 0));
        l.add(new FieldInsnNode(Opcodes.GETFIELD, MODEL, "field_78091_s", "Z"));
        l.add(new InsnNode(Opcodes.POP));
        l.add(new InsnNode(Opcodes.RETURN));
        return l;
    }

    /** The hook call: the model, the entity and the six numbers, then a static call. */
    private static InsnList hook() {
        InsnList l = new InsnList();
        l.add(new VarInsnNode(Opcodes.ALOAD, 0));
        l.add(new VarInsnNode(Opcodes.ALOAD, 1));
        for (int i = 2; i <= 7; i++) l.add(new VarInsnNode(Opcodes.FLOAD, i));
        l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "mod/ModelHooks", "renderBipedPre",
                "(Lnet/minecraft/client/model/ModelBiped;Lnet/minecraft/entity/Entity;FFFFFF)V", false));
        return l;
    }

    private static ClassNode model(InsnList code) {
        ClassNode c = new ClassNode();
        c.name = MODEL;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "func_78088_a", "(Lnet/minecraft/entity/Entity;FFFFFF)V", null, null);
        m.instructions = code;
        c.methods.add(m);
        return c;
    }

    @Test
    void aHookAfterTheCallInTheBodyIsKeyedAfterThatCall() {
        InsnList patched = body();
        patched.insert(patched.get(8), hook()); // right after the pose call
        List<CoremodHookDiscovery.Hook> hooks = CoremodHookDiscovery.hooks(model(body()), model(patched));
        assertEquals(1, hooks.size());
        assertEquals(RENDER + "#after:invokevirtual " + POSE, hooks.getFirst().site());
        // the key the diff gave is kept for places written against it
        assertEquals(RENDER + "#after:aload 0", hooks.getFirst().raw());
    }

    @Test
    void aHookAtTheHeadKeepsItsKey() {
        InsnList patched = body();
        InsnList head = new InsnList(); // the model only, before everything: the diff keys it after the method's first instruction, as before
        head.add(new VarInsnNode(Opcodes.ALOAD, 0));
        head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "mod/ModelHooks", "renderStart", "(Lnet/minecraft/client/model/ModelBiped;)V", false));
        patched.insert(head);
        List<CoremodHookDiscovery.Hook> hooks = CoremodHookDiscovery.hooks(model(body()), model(patched));
        assertEquals(1, hooks.size());
        assertEquals(RENDER + "#after:aload 0", hooks.getFirst().site());
        assertEquals("", hooks.getFirst().raw());
    }
}
