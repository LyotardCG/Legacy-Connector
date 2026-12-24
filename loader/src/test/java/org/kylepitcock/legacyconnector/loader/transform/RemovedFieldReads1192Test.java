package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Fields 1.21.1 no longer has that a 1.19.2 mod reads (found as soft-linked default reads in a pack's link reports): each read becomes the helper of
 * its row in the real C+D chain, so it answers the old value instead of 0 / null.
 */
class RemovedFieldReads1192Test implements Opcodes {
    private static final Mc1201Tables CHAIN = Mc1201Tables.loadChain(ForwardStage.chainFrom("1.19.2"));

    private static MethodInsnNode readThrough(int opcode, String owner, String name, String desc, String paramDesc) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "mod/Reader";
        n.superName = "java/lang/Object";
        String ret = desc.startsWith("L") || desc.startsWith("[") ? "Ljava/lang/Object;" : desc;
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "read", "(" + paramDesc + ")" + ret, null, null);
        if (opcode == GETFIELD) m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new FieldInsnNode(opcode, owner, name, desc));
        m.instructions.add(new InsnNode(ret.equals("I") ? IRETURN : ARETURN));
        m.maxStack = 2;
        m.maxLocals = 1;
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, CHAIN);
        MethodInsnNode call = null;
        for (AbstractInsnNode in : m.instructions) {
            assertTrue(!(in instanceof FieldInsnNode f) || !f.name.equals(name), "the read of " + name + " is gone");
            if (in instanceof MethodInsnNode c) call = c;
        }
        assertNotNull(call, "a helper answers " + name);
        assertEquals(INVOKESTATIC, call.getOpcode());
        return call;
    }

    @Test
    void creativeScreenSelectedTabIndexIsTheLegacyTabOfTheSelectedTab() {
        MethodInsnNode c = readThrough(GETSTATIC, "net/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen", "selectedTab", "I", "");
        assertEquals("org/kylepitcock/legacyconnector/v1_19_2/migrate/ClientGaps1192", c.owner);
        assertEquals("selectedTabIndex", c.name);
        assertEquals("()I", c.desc);
    }

    @Test
    void chunkHolderUnloadedChunkIsTheFailureSide() {
        MethodInsnNode c = readThrough(GETSTATIC, "net/minecraft/server/level/ChunkHolder", "UNLOADED_CHUNK", "Lcom/mojang/datafixers/util/Either;", "");
        assertTrue(c.owner.endsWith("/Round11Compat"), c.owner);
        assertEquals("unloadedChunk", c.name);
    }

    @Test
    void multiNoisePresetParameterSourceIsBuiltFromThePreset() {
        String preset = "net/minecraft/world/level/biome/MultiNoiseBiomeSourceParameterList$Preset";
        MethodInsnNode c = readThrough(GETFIELD, preset, "parameterSource", "Ljava/util/function/Function;", "L" + preset + ";");
        assertEquals("org/kylepitcock/legacyconnector/v1_19_2/migrate/BiomePresets1192", c.owner);
        assertEquals("parameterSource", c.name);
        assertEquals("(L" + preset + ";)Ljava/util/function/Function;", c.desc);
    }

    @Test
    void playerChatMessageSignerIsBuiltFromTheMessage() {
        String msg = "net/minecraft/network/chat/PlayerChatMessage";
        String signer = "Lorg/kylepitcock/legacyconnector/v1_19_2/migrate/LegacyMessageSigner1192;";
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "mod/ChatReader";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "read", "(L" + msg + ";)Ljava/lang/Object;", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, msg, "signer", "()" + signer, false));
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, CHAIN);
        MethodInsnNode c = null;
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode x) c = x;
        assertNotNull(c);
        assertEquals(INVOKESTATIC, c.getOpcode());
        assertEquals("org/kylepitcock/legacyconnector/v1_19_2/migrate/LegacyMessageSigner1192", c.owner);
        assertEquals("of", c.name);
        assertEquals("(L" + msg + ";)" + signer, c.desc);
    }
}
