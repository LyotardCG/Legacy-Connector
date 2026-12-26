package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Mods of 1.16.5 to 1.19.2 get a key's name as the keyboard layout has it; from 1.20.1 on the game's capitals. A key class's super call has it too. */
class KeyNames1192RowsTest {
    private static final String KEY = "net/minecraft/client/KeyMapping", TEXT = "()Lnet/minecraft/network/chat/Component;";

    private static String call(String source, int opcode, String owner, String name) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/OwnKey";
        node.superName = KEY;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "f", "()V", null, null);
        m.instructions.add(new MethodInsnNode(opcode, owner, name, TEXT, false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = m.maxLocals = 4;
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource(source));
        // a super call of the method itself may be marked: the call that takes the key is meant
        MethodInsnNode call = null;
        for (var in : m.instructions) if (in instanceof MethodInsnNode c && !c.owner.endsWith("/SuperCalls")) call = c;
        return call.owner.replaceAll(".*/", "") + "." + call.name;
    }

    @Test
    void theOldNameUpTo1192() {
        String inputKey = "com/mojang/blaze3d/platform/InputConstants$Key";
        for (String source : List.of("1.16.5", "1.17.1", "1.18.2", "1.19.2")) {
            assertEquals("KeyNames1192.message", call(source, Opcodes.INVOKEVIRTUAL, KEY, "getTranslatedKeyMessage"), source);
            assertEquals("KeyNames1192.displayName", call(source, Opcodes.INVOKEVIRTUAL, inputKey, "getDisplayName"), source);
            assertEquals("KeyNames1192.superMessage", call(source, Opcodes.INVOKESPECIAL, KEY, "getTranslatedKeyMessage"), source);
        }
        assertEquals("KeyMapping.getTranslatedKeyMessage", call("1.20.1", Opcodes.INVOKEVIRTUAL, KEY, "getTranslatedKeyMessage"));
        assertEquals("InputConstants$Key.getDisplayName", call("1.20.1", Opcodes.INVOKEVIRTUAL, inputKey, "getDisplayName"));
    }
}
