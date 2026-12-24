package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A mod's SoundEvent subclass: {@code super(location)} becomes the constructor of the variable range factory, (location, 16.0F, false). */
class SoundEventSuper1165Test {
    private static final String SOUND = "net/minecraft/sounds/SoundEvent";
    private static final String RL = "Lnet/minecraft/resources/ResourceLocation;";

    @Test
    void theSuperCallTakesTheVariableRangeArguments() {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "x/CategorizedSound";
        node.superName = SOUND;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "(" + RL + ")V", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, SOUND, "<init>", "(" + RL + ")V", false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxLocals = 2;
        m.maxStack = 2;
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource("1.16.5"));
        List<String> calls = new ArrayList<>();
        List<Object> constants = new ArrayList<>();
        boolean iconst0 = false;
        for (var insn : node.methods.get(0).instructions) {
            if (insn instanceof MethodInsnNode c) calls.add(c.owner + "." + c.name + c.desc);
            if (insn instanceof LdcInsnNode l) constants.add(l.cst);
            if (insn.getOpcode() == Opcodes.ICONST_0) iconst0 = true;
        }
        assertTrue(calls.contains(SOUND + ".<init>(" + RL + "FZ)V"), calls.toString());
        assertEquals(List.of(16.0F), constants);
        assertTrue(iconst0, "newSystem = false");
    }
}
