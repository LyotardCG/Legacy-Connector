package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.ClassNode;

/** Two legacy interfaces renamed to one leave the class with one entry of it (the JVM refuses a repeated interface with a ClassFormatError). */
class RepeatedInterfaceTest {
    private static List<String> merged(String... interfaces) {
        ClassNode n = new ClassNode();
        n.interfaces = new java.util.ArrayList<>(List.of(interfaces));
        MergedTypes.apply(n);
        return n.interfaces;
    }

    @Test void aRepeatedInterfaceIsNamedOnce() {
        assertEquals(List.of("a/Model", "b/Other"), merged("a/Model", "b/Other", "a/Model"));
    }

    @Test void othersKeepTheirOrder() {
        assertEquals(List.of("b/B", "a/A"), merged("b/B", "a/A"));
        assertEquals(List.of(), merged());
    }
}
