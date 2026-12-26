package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;

class MenuDirt1192Test {
    /** A mod's hook finds its constant only when the compiler left all three in the method, each once. */
    @Test
    void theMixinsHoldEachNumberOnceAsAConstant() throws Exception {
        for (String mixin : List.of("ScreenDirt1192Mixin", "ListDirt1192Mixin")) {
            ClassNode node = new ClassNode();
            try (InputStream in = MenuDirt1192Test.class.getClassLoader().getResourceAsStream("org/kylebeep/legacyconnector/mixin/" + mixin + ".class")) {
                new ClassReader(in).accept(node, 0);
            }
            List<Object> constants = new ArrayList<>();
            for (MethodNode m : node.methods) {
                if (!m.name.equals("legacyconnector$dirt") || !m.desc.endsWith("/MenuDirt1192;")) continue;
                for (AbstractInsnNode i : m.instructions) {
                    if (i instanceof IntInsnNode n) constants.add(n.operand);
                    if (i instanceof LdcInsnNode l) constants.add(l.cst);
                }
            }
            assertEquals(List.of(64, 32, 32.0F), constants, mixin);
        }
    }

    @Test
    void whatIsNoScreenOrListHasTheGamesNumbers() {
        assertSame(MenuDirt1192.GAME, MenuDirt1192.of(new Object()));
        assertEquals(new MenuDirt1192(64, 32, 32.0F), MenuDirt1192.GAME);
        MenuDirt1192 mod = new MenuDirt1192(20, 10, 64.0F);
        assertSame(mod, MenuDirt1192.of((MenuDirt1192.Source) () -> mod));
    }
}
