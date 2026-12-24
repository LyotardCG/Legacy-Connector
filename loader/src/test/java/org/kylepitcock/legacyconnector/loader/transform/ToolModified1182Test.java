package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.ACC_PUBLIC;
import static org.objectweb.asm.Opcodes.ACC_STATIC;
import static org.objectweb.asm.Opcodes.ALOAD;
import static org.objectweb.asm.Opcodes.ARETURN;
import static org.objectweb.asm.Opcodes.INVOKESPECIAL;
import static org.objectweb.asm.Opcodes.INVOKESTATIC;
import static org.objectweb.asm.Opcodes.INVOKEVIRTUAL;

import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Forge 37-40's block {@code getToolModifiedState(state, level, pos, player, stack, toolAction)}: a log block that overrides it (stripping) answers
 * NeoForge's {@code getToolModifiedState(state, context, ability, simulate)} through the {@code self:} bridge, its super call goes to the layer's
 * default, and a mod's call of the old method (a dispenser or a soap that strips or scrapes a block) asks NeoForge's question.
 */
class ToolModified1182Test {

    private static final String PILLAR = "net/minecraft/world/level/block/RotatedPillarBlock";
    private static final String BLOCK = "net/minecraft/world/level/block/Block";
    private static final String TOOLS = "org/kylepitcock/legacyconnector/v1_18_2/migrate/Tools1182";
    private static final String OLD = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/neoforged/neoforge/common/ItemAbility;)"
            + "Lnet/minecraft/world/level/block/state/BlockState;";
    private static final String NEW = "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/item/context/UseOnContext;"
            + "Lnet/neoforged/neoforge/common/ItemAbility;Z)Lnet/minecraft/world/level/block/state/BlockState;";

    @Test
    void aLogsOverrideAnswersNeoForgesQuestionAndItsSuperCallGoesToTheDefault() {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = ACC_PUBLIC;
        n.name = "test/WoodBlock";
        n.superName = PILLAR;
        n.interfaces = new ArrayList<>();
        MethodNode strip = new MethodNode(ACC_PUBLIC, "getToolModifiedState", OLD, null, null);
        for (int i = 0; i <= 6; i++) strip.instructions.add(new VarInsnNode(ALOAD, i));
        strip.instructions.add(new MethodInsnNode(INVOKESPECIAL, PILLAR, "getToolModifiedState", OLD, false));
        strip.instructions.add(new InsnNode(ARETURN));
        n.methods.add(strip);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource("1.18.2"));

        assertTrue(n.interfaces.contains(TOOLS + "$Modified"), "the class answers through the layer's interface");
        MethodNode bridge = null;
        for (MethodNode m : n.methods) if (m.name.equals("getToolModifiedState") && m.desc.equals(NEW)) bridge = m;
        assertNotNull(bridge, "NeoForge's getToolModifiedState is bridged");
        boolean helper = false;
        for (AbstractInsnNode insn : bridge.instructions) {
            if (insn instanceof MethodInsnNode mi && mi.getOpcode() == INVOKESTATIC && mi.owner.equals(TOOLS) && mi.name.equals("toolModifiedByOverride")) {
                helper = true;
            }
        }
        assertTrue(helper, "the bridge is answered by the self: helper");
        // the super call is the layer's default (marked by SuperCalls enter/exit around it), not the game's method
        boolean base = false;
        for (AbstractInsnNode insn : strip.instructions) {
            if (!(insn instanceof MethodInsnNode mi)) continue;
            assertTrue(mi.getOpcode() != INVOKESPECIAL || !mi.name.equals("getToolModifiedState"), "no super call of the old method is left");
            if (mi.getOpcode() == INVOKESTATIC && mi.owner.equals(TOOLS) && mi.name.equals("baseToolModifiedState")) base = true;
        }
        assertTrue(base, "the super call goes to the layer's default");
    }

    @Test
    void aCallOfTheOldMethodAsksNeoForge() {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = ACC_PUBLIC;
        n.name = "test/Soap";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "clean", "(L" + BLOCK + ";" + OLD.substring(1), null, null);
        for (int i = 0; i <= 6; i++) m.instructions.add(new VarInsnNode(ALOAD, i));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, BLOCK, "getToolModifiedState", OLD, false));
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource("1.18.2"));
        MethodInsnNode call = null;
        for (AbstractInsnNode insn : m.instructions) if (insn instanceof MethodInsnNode mi) call = mi;
        assertEquals(INVOKESTATIC, call.getOpcode());
        assertEquals(TOOLS, call.owner);
        assertEquals("blockToolModifiedState", call.name);
    }
}
