package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Forge's {@code shouldCheckWeakPower} took a level reader up to 1.19.2: the game calls a mod block's override, and the mod's calls and super calls link. */
class WeakPower1192RowsTest implements Opcodes {
    private static final String BLOCK = "net/minecraft/world/level/block/Block", STATE = "net/minecraft/world/level/block/state/BlockState";
    private static final String TAIL = "Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z", NAME = "shouldCheckWeakPower";
    private static final String READER = "Lnet/minecraft/world/level/LevelReader;" + TAIL, GETTER = "Lnet/minecraft/world/level/SignalGetter;" + TAIL;

    private static MethodNode calling(String name, String desc, int opcode, String owner, String calledDesc) {
        MethodNode m = new MethodNode(ACC_PUBLIC, name, desc, null, null);
        int slot = opcode == INVOKESPECIAL ? 0 : 1;
        int count = Type.getArgumentTypes(calledDesc).length + 1;
        for (int i = 0; i < count; i++) m.instructions.add(new VarInsnNode(ALOAD, slot++));
        m.instructions.add(new MethodInsnNode(opcode, owner, NAME, calledDesc, false));
        m.instructions.add(new InsnNode(IRETURN));
        m.maxStack = m.maxLocals = 6;
        return m;
    }

    private static List<String> calls(ClassNode n, String name, String desc) {
        List<String> out = new ArrayList<>();
        for (MethodNode m : n.methods) if (m.name.equals(name) && m.desc.equals(desc)) for (AbstractInsnNode in : m.instructions)
            if (in instanceof MethodInsnNode c) out.add(c.owner + c.desc);
        return out;
    }

    @Test
    void overridesSuperCallsAndCallsUseTheSignalGetter() {
        for (String version : new String[] {"1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18.2", "1.19.2"}) {
            ClassNode n = new ClassNode();
            n.version = V1_8;
            n.access = ACC_PUBLIC;
            n.name = "test/Lamp";
            n.superName = BLOCK;
            n.methods.add(calling(NAME, "(L" + STATE + ";" + READER, INVOKESPECIAL, BLOCK, "(L" + STATE + ";" + READER));
            n.methods.add(calling("ask", "(L" + STATE + ";" + READER, INVOKEVIRTUAL, STATE, "(" + READER));
            Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource(version));
            assertEquals(List.of("test/Lamp(L" + STATE + ";" + READER), calls(n, NAME, "(L" + STATE + ";" + GETTER), version);
            assertEquals(List.of(BLOCK + "(L" + STATE + ";" + GETTER), calls(n, NAME, "(L" + STATE + ";" + READER), version);
            assertEquals(List.of(STATE + "(" + GETTER), calls(n, "ask", "(L" + STATE + ";" + READER), version);
        }
    }
}
