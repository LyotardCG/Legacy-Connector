package org.kylepitcock.legacyconnector.loader;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.transform.Mc172Calls;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

/** Minecraft 1.7.2 as a source version of the 1.7.10 shim: the toggle, what counts as 1.7.2, and the authlib call rewrite. */
class Mc172JarsTest {
    @BeforeEach
    @AfterEach
    void reset() {
        System.clearProperty(Mc172Jars.PROPERTY);
        Mc172Jars.configure(new Properties());
    }

    @Test
    void onByDefaultAndSwitchable() {
        assertTrue(Mc172Jars.enabled());
        Properties p = new Properties();
        p.setProperty(Mc172Jars.CONFIG_KEY, "false");
        Mc172Jars.configure(p);
        assertFalse(Mc172Jars.enabled());
        System.setProperty(Mc172Jars.PROPERTY, "true");
        assertTrue(Mc172Jars.enabled(), "the system property wins");
    }

    @Test
    void onlyAnExactDeclarationIsOneSevenTwo() {
        assertTrue(Mc172Jars.namesOnly172("1.7.2"));
        assertTrue(Mc172Jars.namesOnly172("[1.7.2]"));
        assertTrue(Mc172Jars.namesOnly172("1.7.2-10.12.0.1000"));
        assertFalse(Mc172Jars.namesOnly172("1.7.10"));
        assertFalse(Mc172Jars.namesOnly172("[1.7.2,1.7.10]"));
        assertFalse(Mc172Jars.namesOnly172("1.7.20"));
        assertFalse(Mc172Jars.namesOnly172(null));
        assertSame(LegacyVersion.V1_7_10, LegacyVersion.fromMinecraftVersion("1.7.2"));
        assertSame(LegacyVersion.V1_7_10, LegacyVersion.V1_7_2.forward());
        assertEquals(LegacyVersion.V1_7_10.shimPrefix(), LegacyVersion.V1_7_2.linkPrefix());
    }

    @Test
    void gameProfileStringIdBecomesUuid() {
        ClassNode node = new ClassNode();
        node.name = "m/Fake";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "make", "()V", null, null);
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "com/mojang/authlib/GameProfile", "<init>", "(Ljava/lang/String;Ljava/lang/String;)V", false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(m);
        assertEquals(1, Mc172Calls.apply(node));
        MethodInsnNode ctor = null;
        for (var i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            if (i instanceof MethodInsnNode c && c.name.equals("<init>")) ctor = c;
        }
        assertNotNull(ctor);
        assertEquals("(Ljava/util/UUID;Ljava/lang/String;)V", ctor.desc);
        assertEquals(0, Mc172Calls.apply(node), "already rewritten");
    }
}
