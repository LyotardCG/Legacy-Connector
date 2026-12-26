package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Command lines in the code of local 1.14.4 and 1.20.1 mods. */
class CommandLines1201PassTest {
    private static ClassNode node(String line, String called) {
        ClassNode node = new ClassNode();
        node.name = "mod/Procedure";
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "run", "()V", null, null);
        m.instructions.add(new LdcInsnNode(line));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/commands/Commands", called,
                "(Lnet/minecraft/commands/CommandSourceStack;Ljava/lang/String;)I", false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(m);
        return node;
    }

    private static String line(String line, String called) {
        ClassNode node = node(line, called);
        CommandLines1201Pass.apply(node);
        return (String) ((LdcInsnNode) node.methods.get(0).instructions.getFirst()).cst;
    }

    @Test
    void aLineTheCodeRunsIsConverted() {
        for (String called : new String[] {"performCommand", "performPrefixedCommand"}) {
            assertEquals("/give @p minecraft:enchanted_book[minecraft:stored_enchantments={\"levels\":{\"minecraft:aqua_affinity\":1}}]",
                    line("/give @p enchanted_book{StoredEnchantments:[{id:\"minecraft:aqua_affinity\",lvl:1s}]}", called));
        }
        assertEquals("/particle minecraft:block{block_state:\"minecraft:birch_log\"} ~ ~1 ~ 0.2 0.2 0.2 0.1 5 force",
                line("/particle minecraft:block birch_log ~ ~1 ~ 0.2 0.2 0.2 0.1 5 force", "performPrefixedCommand"));
        assertEquals("/summon item ~ ~ ~ {Item:{id:\"mod:beefribs\",count:1}}", line("/summon item ~ ~ ~ {Item:{id:\"mod:beefribs\",Count:1b}}", "performPrefixedCommand"));
    }

    @Test
    void anyOtherTextStays() {
        for (String s : new String[] {"/particle minecraft:dust ", "gamerule doDaylightCycle false", "give up {Count:1b}", "say particle block stone"})
            assertEquals(s, line(s, "performPrefixedCommand"));
        assertEquals("particle block stone ~ ~ ~", line("particle block stone ~ ~ ~", "log"));
    }
}
