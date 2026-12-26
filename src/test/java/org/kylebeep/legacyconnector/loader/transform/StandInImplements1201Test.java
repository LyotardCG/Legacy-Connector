package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * {@code forward/1.20.1/stand-in-implements.tsv} is exactly what the compiled stand-ins declare of the methods {@code mc-defaults.tsv} rows add: a missing row
 * puts a default over the stand-in's own method, an extra one leaves a mod class without a method 1.21.1 declares abstract.
 */
class StandInImplements1201Test {
    private static Set<String> rows(ForwardStage stage, String file) {
        byte[] data = stage.read(file);
        Set<String> out = new TreeSet<>();
        if (data != null) new String(data, StandardCharsets.UTF_8).lines().filter(l -> !l.isBlank() && !l.startsWith("#")).forEach(out::add);
        return out;
    }

    @Test
    void rowsAreWhatTheStandInsDeclare() throws IOException {
        Set<String> keys = new HashSet<>();
        for (ForwardStage stage : ForwardStage.ALL) {
            for (String l : rows(stage, "mc-defaults.tsv")) {
                String[] c = l.split("\t");
                keys.add(c[1] + c[2]);
                if (c.length > 4 && !c[4].equals("-")) keys.add(c[4]);
            }
        }
        assertFalse(keys.isEmpty());
        Set<String> declared = new TreeSet<>();
        for (String name : Mc1201Hierarchy.standInNames()) {
            try (InputStream in = StandInImplements1201Test.class.getResourceAsStream("/" + name + ".class")) {
                assertNotNull(in, name + " is compiled");
                ClassNode n = new ClassNode();
                new ClassReader(in).accept(n, ClassReader.SKIP_CODE);
                for (MethodNode m : n.methods) {
                    if ((m.access & Opcodes.ACC_ABSTRACT) == 0 && keys.contains(m.name + m.desc)) declared.add(name + "\t" + m.name + m.desc);
                }
            }
        }
        assertEquals(String.join("\n", declared), String.join("\n", rows(ForwardStage.D_1201, "stand-in-implements.tsv")));
    }
}
