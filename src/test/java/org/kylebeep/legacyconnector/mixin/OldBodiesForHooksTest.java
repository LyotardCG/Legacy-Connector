package org.kylebeep.legacyconnector.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Old method bodies the layer puts back for mods' hooks, as compiled: hooks find their place by the order of calls, jumps and variables. */
class OldBodiesForHooksTest {
    /** The class is read, never loaded: Mixin forbids loading one. */
    private static MethodNode body(String mixin, String method) throws IOException {
        ClassNode n = new ClassNode();
        try (var in = OldBodiesForHooksTest.class.getResourceAsStream("/org/kylebeep/legacyconnector/mixin/" + mixin + ".class")) {
            new ClassReader(in).accept(n, ClassReader.SKIP_DEBUG);
        }
        return n.methods.stream().filter(m -> m.name.equals(method)).findFirst().orElseThrow();
    }

    /** 1.16.5 and 1.18.2: count = 0; per part {add, count++}; the main hand {create, add}, count++. The count is the first variable. */
    @Test
    void theSkinScreenCountsItsButtonsInTheFirstVariable() throws IOException {
        List<String> seen = new ArrayList<>();
        for (AbstractInsnNode in : body("SkinScreenInitLegacy1182Mixin", "lc$legacyInit").instructions) {
            if (in instanceof MethodInsnNode c && (c.name.equals("addButton") || c.name.equals("createButton"))) seen.add(c.name);
            if (in instanceof IincInsnNode i) seen.add("count" + i.var);
            if (in instanceof VarInsnNode v && v.getOpcode() == Opcodes.ISTORE) seen.add("store" + v.var);
        }
        assertEquals(List.of("store1", "addButton", "count1", "createButton", "addButton", "count1", "count1"), seen);
    }

    /** Forge 36.2.39: the first getBlock is the block below, the field before the first IF_ACMPNE is end stone, the next one the plant. */
    @Test
    void theChorusFlowerComparesWithEndStoneFirst() throws IOException {
        List<String> seen = new ArrayList<>();
        for (AbstractInsnNode in : body("ChorusFlowerGroundLegacy1165Mixin", "lc$legacyGround").instructions) {
            if (in instanceof MethodInsnNode c && c.name.equals("getBlock")) seen.add(c.owner + "." + c.name);
            if (in instanceof JumpInsnNode j && j.getOpcode() == Opcodes.IF_ACMPNE) seen.add("unless " + ((FieldInsnNode) in.getPrevious()).name);
        }
        assertEquals(List.of("net/minecraft/world/level/block/state/BlockState.getBlock", "unless END_STONE", "unless plant"), seen);
    }
}
