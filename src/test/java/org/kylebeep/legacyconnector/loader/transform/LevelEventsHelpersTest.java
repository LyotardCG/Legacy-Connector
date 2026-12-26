package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LevelEvents1201;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;

/** The level event pass writes calls of the runtime by name and descriptor: each of them has to exist there. */
class LevelEventsHelpersTest implements Opcodes {
    private static final String LEVEL = "net/minecraft/world/level/Level", POS = "Lnet/minecraft/core/BlockPos;", PLAIN = "(I" + POS + "I)V";
    private static final String PACKET = "net/minecraft/network/protocol/game/ClientboundLevelEventPacket", RENDERER = "net/minecraft/client/renderer/LevelRenderer";

    private static MethodNode method(String name, String owner, int opcode, String called, String desc) {
        MethodNode m = new MethodNode(ACC_PUBLIC, name, PLAIN, null, null);
        boolean packet = called.equals("<init>");
        if (packet) {
            m.instructions.add(new TypeInsnNode(NEW, owner));
            m.instructions.add(new InsnNode(DUP));
        } else {
            m.instructions.add(new VarInsnNode(ALOAD, 0));
        }
        m.instructions.add(new VarInsnNode(ILOAD, 1));
        m.instructions.add(new VarInsnNode(ALOAD, 2));
        m.instructions.add(new VarInsnNode(ILOAD, 3));
        if (packet) m.instructions.add(new InsnNode(ICONST_0));
        m.instructions.add(new MethodInsnNode(opcode, owner, called, desc, false));
        if (packet) m.instructions.add(new InsnNode(POP));
        m.instructions.add(new InsnNode(RETURN));
        m.maxStack = 6;
        m.maxLocals = 4;
        return m;
    }

    private static List<String> translated(String superName, MethodNode m, int era) throws Exception {
        ClassNode node = new ClassNode();
        node.version = V17;
        node.access = ACC_PUBLIC;
        node.name = "mod/Sender";
        node.superName = superName;
        node.methods.add(m);
        assertTrue(LevelEvents1201Pass.apply(node, new Mc1201Hierarchy().add(node), era) > 0);
        new Analyzer<>(new BasicVerifier()).analyze(node.name, m);
        Set<String> there = new HashSet<>();
        Arrays.stream(LevelEvents1201.class.getDeclaredMethods()).forEach(h -> there.add(h.getName() + Type.getMethodDescriptor(h)));
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c) {
            out.add(c.name);
            if (c.owner.equals(Type.getInternalName(LevelEvents1201.class))) assertTrue(there.contains(c.name + c.desc), c.name + c.desc);
        }
        return out;
    }

    @Test
    void everyHelperExists() throws Exception {
        for (int era = 0; era < 4; era++) {
            assertEquals(List.of("modData", "modType", "gameType", "gameData", "levelEvent"), translated(LEVEL, method("levelEvent", LEVEL, INVOKESPECIAL, "levelEvent", PLAIN), era));
            assertEquals(List.of("gameType", "gameData", "levelEvent"), translated(LEVEL, method("send", LEVEL, INVOKEVIRTUAL, "levelEvent", PLAIN), era));
        }
    }

    /** What a mod hands to the client past the level: its own packet and a call of the renderer. */
    @Test
    void packetsAndTheRenderersEventsAreTranslated() throws Exception {
        assertEquals(List.of("gameType", "gameData", "<init>"), translated("java/lang/Object", method("send", PACKET, INVOKESPECIAL, "<init>", "(I" + POS + "IZ)V"), 1));
        assertEquals(List.of("gameType", "gameData", "levelEvent"), translated("java/lang/Object", method("send", RENDERER, INVOKEVIRTUAL, "levelEvent", PLAIN), 1));
    }

    /** A handler in place of the game's own call is given the game's number: it has the mod's there and hands it on as the game's. */
    @Test
    void aRedirectedEventIsNotTranslatedTwice() throws Exception {
        org.kylebeep.legacyconnector.GameForTests.boot();
        MethodNode m = method("instead", RENDERER, INVOKEVIRTUAL, "levelEvent", PLAIN);
        m.access |= ACC_STATIC;
        m.desc = "(L" + RENDERER + ";I" + POS + "I)V";
        assertEquals(List.of("gameType", "gameData", "levelEvent"), translated("java/lang/Object", m, 1), "any other method (the handler's head: LevelEventHooks1201Test)");
        for (int type : new int[] {1011, 0x4C430000 + 1011, 0x4C430000 + 1005, 1023})
            assertEquals(type, LevelEvents1201.gameType(null, LevelEvents1201.modType(type, 1), LevelEvents1201.modData(null, type, 0, 1), 1));
    }
}
