package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** Scorge (modLoader="scorge") jars become Java-loader jars: javafml in mods.toml, @Mod on each entry class with a public no-argument constructor. */
class ScorgeEntries1201Test {
    private static final String TOML = """
            modLoader="scorge"
            loaderVersion="[3.1,)"
            license="LGPL"

            #First
            [[mods]]
            \tmodId="first_mod"
            \tentryClass="org.example.first.FirstMod"
            \tversion="1.0"

            [[dependencies.first_mod]]
            \tmodId="forge"
            \tmandatory=true

            #Second
            [[mods]]
            \tmodId="second_mod"
            \tdisplayName="Second"
            \tentryClass="org.example.second.SecondMod"
            """;

    @Test
    void entriesAndLoaderAreRead() {
        assertTrue(ScorgeEntries1201.isScorge(TOML));
        assertFalse(ScorgeEntries1201.isScorge("modLoader=\"javafml\"\n"));
        assertEquals(Map.of("org/example/first/FirstMod", "first_mod", "org/example/second/SecondMod", "second_mod"), ScorgeEntries1201.entries(TOML));
        String fml = ScorgeEntries1201.javaFml(TOML);
        assertTrue(fml.startsWith("modLoader=\"javafml\"\n"));
        assertEquals(TOML.substring(TOML.indexOf('\n')), fml.substring(fml.indexOf('\n')));
    }

    @Test
    void entryClassesBecomeModClasses() {
        ClassNode first = clazz("org/example/first/FirstMod", Opcodes.ACC_PRIVATE);
        ClassNode other = clazz("org/example/first/Helper", Opcodes.ACC_PUBLIC);
        assertEquals(1, ScorgeEntries1201.apply(List.of(first, other), TOML));
        AnnotationNode mod = first.visibleAnnotations.get(0);
        assertEquals("Lnet/neoforged/fml/common/Mod;", mod.desc);
        assertEquals(List.of("value", "first_mod"), mod.values);
        assertEquals(Opcodes.ACC_PUBLIC, first.methods.get(0).access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PRIVATE));
        assertNull(other.visibleAnnotations);
        assertEquals(0, ScorgeEntries1201.apply(List.of(clazz("org/example/first/FirstMod", Opcodes.ACC_PUBLIC)), "modLoader=\"javafml\"\n"));
    }

    private static ClassNode clazz(String name, int ctorAccess) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = name;
        n.superName = "java/lang/Object";
        n.methods.add(new MethodNode(ctorAccess, "<init>", "()V", null, null));
        return n;
    }
}
