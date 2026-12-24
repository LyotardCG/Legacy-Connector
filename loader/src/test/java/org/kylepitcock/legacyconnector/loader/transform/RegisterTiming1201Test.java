package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

class RegisterTiming1201Test implements Opcodes {
    private static final String EVENT = RegisterTiming1201.EVENT;
    private static final String KEY = "Lnet/minecraft/resources/ResourceKey;";

    /** {@code static void on(RegisterEvent e) { if (!e.getRegistryKey().equals(FLUIDS)) return; Queue.run(); [extra] }} */
    private static MethodNode handler(MethodInsnNode extra) {
        MethodNode m = new MethodNode(ACC_STATIC, "on", "(L" + EVENT + ";)V", null, null);
        LabelNode go = new LabelNode();
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, EVENT, "getRegistryKey", RegisterTiming1201.KEY_DESC, false));
        m.instructions.add(new FieldInsnNode(GETSTATIC, "m/Keys", "FLUIDS", KEY));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, "java/lang/Object", "equals", "(Ljava/lang/Object;)Z", false));
        m.instructions.add(new JumpInsnNode(IFNE, go));
        m.instructions.add(new InsnNode(RETURN));
        m.instructions.add(go);
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, "m/Queue", "run", "()V", false));
        if (extra != null) m.instructions.add(extra);
        m.instructions.add(new InsnNode(RETURN));
        return m;
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (var in : m.instructions) if (in instanceof MethodInsnNode c) out.add(c.owner + "." + c.name);
        return out;
    }

    @Test
    void aHandlerThatOnlyReadsTheKeyReadsItThroughTheTimingHelper() {
        ClassNode n = new ClassNode();
        n.name = "m/Late";
        MethodNode m = handler(null);
        n.methods.add(m);
        assertEquals(1, RegisterTiming1201.apply(n));
        assertEquals(List.of(RegisterTiming1201.HELPER + ".timingKey", "java/lang/Object.equals", "m/Queue.run"), calls(m));
    }

    @Test
    void aHandlerThatRegistersOrHandsTheEventOnKeepsItsKeyRead() {
        ClassNode n = new ClassNode();
        n.name = "m/Own";
        MethodNode registers = handler(new MethodInsnNode(INVOKESTATIC, "m/Fluids", "register", "()V", false));
        MethodNode handsOn = handler(null);
        handsOn.instructions.insert(handsOn.instructions.getLast().getPrevious(), new VarInsnNode(ALOAD, 0));
        handsOn.instructions.insert(handsOn.instructions.getLast().getPrevious(), new MethodInsnNode(INVOKESTATIC, "m/Other", "take", "(L" + EVENT + ";)V", false));
        n.methods.add(registers);
        n.methods.add(handsOn);
        assertEquals(0, RegisterTiming1201.apply(n));
        assertTrue(calls(registers).contains(EVENT + ".getRegistryKey"));
        assertTrue(calls(handsOn).contains(EVENT + ".getRegistryKey"));
    }
}
