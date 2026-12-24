package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Issue 659 (Ripples of the Past's advancement predicates): 1.16's {@code MinMaxBounds.Floats} is 1.17's {@code Doubles}. Stage A1 renames the class,
 * and its float members reach the double ones through the real 1.16.5 chain.
 */
class Bounds1165Test implements Opcodes {
    private static final String D = "net/minecraft/advancements/critereon/MinMaxBounds$Doubles";
    private static final String H = "org/kylepitcock/legacyconnector/v1_16_5/migrate/Bounds1165";

    @Test
    void floatsIsRenamedToDoubles() throws Exception {
        try (var in = ForwardStage.A1_1165.open("mc-classes.tsv")) {
            String t = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(t.contains("net/minecraft/advancements/critereon/MinMaxBounds$Floats\t" + D + "\t"));
        }
    }

    @Test
    void theFloatMembersReachTheHelpers() {
        ClassNode n = GuiGaps1165Test.cls("test/StatsPredicate", "java/lang/Object");
        MethodNode m = GuiGaps1165Test.body(n,
                new MethodInsnNode(INVOKEVIRTUAL, D, "matches", "(F)Z", false),
                new MethodInsnNode(INVOKESTATIC, D, "between", "(FF)L" + D + ";", false),
                new MethodInsnNode(INVOKESTATIC, D, "atLeast", "(F)L" + D + ";", false));
        GuiGaps1165Test.apply(n);

        MethodInsnNode matches = GuiGaps1165Test.find(m, H, "matches");
        assertNotNull(matches);
        assertEquals("(L" + D + ";F)Z", matches.desc);
        assertNotNull(GuiGaps1165Test.find(m, H, "between"));
        assertNotNull(GuiGaps1165Test.find(m, H, "atLeast"));
    }
}
