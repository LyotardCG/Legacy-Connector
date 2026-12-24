package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Loss row 66: a 1.16 mod's fake player, {@code new ServerPlayer(server, level, profile, new ServerPlayerGameMode(level))} or the same as its subclass's
 * {@code super(...)} call, is built with 1.21.1's constructor (server, level, profile, client information); the game mode made before the player is dropped.
 */
class FakePlayer1165Test implements Opcodes {
    private static final String SERVER = "Lnet/minecraft/server/MinecraftServer;";
    private static final String LEVEL = "Lnet/minecraft/server/level/ServerLevel;";
    private static final String PROFILE = "Lcom/mojang/authlib/GameProfile;";
    private static final String MODE = "net/minecraft/server/level/ServerPlayerGameMode";
    private static final String PLAYER = "net/minecraft/server/level/ServerPlayer";
    private static final String NEW_DESC = "(" + SERVER + LEVEL + PROFILE + "Lnet/minecraft/server/level/ClientInformation;)V";

    /** Pushes server, level, profile and {@code new ServerPlayerGameMode(level)}, then calls the 1.16 constructor. */
    private static void build(MethodNode m, int server, int level, int profile) {
        m.instructions.add(new VarInsnNode(ALOAD, server));
        m.instructions.add(new VarInsnNode(ALOAD, level));
        m.instructions.add(new VarInsnNode(ALOAD, profile));
        m.instructions.add(new TypeInsnNode(NEW, MODE));
        m.instructions.add(new InsnNode(DUP));
        m.instructions.add(new VarInsnNode(ALOAD, level));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, MODE, "<init>", "(" + LEVEL + ")V", false));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, PLAYER, "<init>", "(" + SERVER + LEVEL + PROFILE + "L" + MODE + ";)V", false));
    }

    private static List<MethodInsnNode> calls(MethodNode m) {
        List<MethodInsnNode> out = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) out.add(c);
        return out;
    }

    private static void check(MethodNode m) {
        boolean newMode = false;
        for (AbstractInsnNode in : m.instructions) newMode |= in instanceof TypeInsnNode t && t.getOpcode() == NEW && t.desc.equals(MODE);
        assertTrue(!newMode, "no game mode is made before the player");
        MethodInsnNode ctor = null;
        boolean mode = false;
        for (MethodInsnNode c : calls(m)) {
            if (c.owner.equals(PLAYER) && c.name.equals("<init>")) ctor = c;
            mode |= c.name.equals("gameModeBeforePlayer");
        }
        assertTrue(mode, "the game mode comes from the layer");
        assertEquals(NEW_DESC, ctor.desc);
    }

    @Test
    void aFakePlayerIsBuiltWith121Constructor() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/PylonTile";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "fake", "(" + SERVER + LEVEL + PROFILE + ")L" + PLAYER + ";", null, null);
        m.instructions.add(new TypeInsnNode(NEW, PLAYER));
        m.instructions.add(new InsnNode(DUP));
        build(m, 0, 1, 2);
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource("1.16.5"));
        check(m);
    }

    @Test
    void aFakePlayerSubclassCallsThe121SuperConstructor() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/FakePlayer";
        n.superName = PLAYER;
        MethodNode m = new MethodNode(ACC_PUBLIC, "<init>", "(" + SERVER + LEVEL + PROFILE + ")V", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        build(m, 1, 2, 3);
        m.instructions.add(new InsnNode(RETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource("1.16.5"));
        check(m);
    }
}
