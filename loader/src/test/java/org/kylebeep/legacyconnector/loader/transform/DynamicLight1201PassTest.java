package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

class DynamicLight1201PassTest {
    private static ClassNode block(String method, String desc) {
        ClassNode node = new ClassNode();
        node.name = "mod/Lamp";
        node.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, method, desc, null, null));
        return node;
    }

    private static long flags(ClassNode node) {
        return node.methods.stream().filter(m -> m.name.equals(DynamicLight1201Pass.FLAG)).count();
    }

    @Test
    void aPositionalLightOverrideSaysItsLightIsDynamic() {
        ClassNode node = block("getLightEmission", DynamicLight1201Pass.EMISSION_DESC);
        assertEquals(1, DynamicLight1201Pass.apply(node));
        assertEquals(1, flags(node));
        assertEquals(0, DynamicLight1201Pass.apply(node), "a class with the flag keeps its own");
        assertEquals(1, flags(node));
    }

    @Test
    void otherClassesStayAsTheyAre() {
        assertEquals(0, DynamicLight1201Pass.apply(block("getLightBlock", DynamicLight1201Pass.EMISSION_DESC)));
        assertEquals(0, DynamicLight1201Pass.apply(block("getLightEmission", "()I")));
    }
}
