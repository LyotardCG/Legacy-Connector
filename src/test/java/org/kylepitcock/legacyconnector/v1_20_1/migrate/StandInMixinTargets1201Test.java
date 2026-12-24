package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The loader lets a mixin apply to a class stand-in when the stand-in declares every member the mixin reaches, from the member list in
 * {@code forward/1.20.1/stand-in-mixin-targets.tsv} (it cannot read the layer's classes while it translates). The list must be exactly the stand-in's declared
 * members: a missing row drops a mixin that would apply, an extra one lets through a mixin Mixin would refuse at boot.
 */
class StandInMixinTargets1201Test {
    private static Map<String, TreeSet<String>> table() throws IOException {
        Map<String, TreeSet<String>> out = new TreeMap<>();
        try (InputStream in = StandInMixinTargets1201Test.class.getResourceAsStream("/legacyconnector/forward/1.20.1/stand-in-mixin-targets.tsv")) {
            assertNotNull(in, "stand-in-mixin-targets.tsv is on the test class path");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] c = line.split("\t");
                out.computeIfAbsent(c[0], k -> new TreeSet<>()).add(c[1]);
            }
        }
        return out;
    }

    private static TreeSet<String> declared(String name) throws IOException {
        TreeSet<String> out = new TreeSet<>();
        try (InputStream in = StandInMixinTargets1201Test.class.getResourceAsStream("/" + name + ".class")) {
            assertNotNull(in, name + " is compiled");
            ClassNode n = new ClassNode();
            new ClassReader(in).accept(n, ClassReader.SKIP_CODE);
            for (FieldNode f : n.fields) if ((f.access & Opcodes.ACC_SYNTHETIC) == 0) out.add(f.name + ":" + f.desc);
            for (MethodNode m : n.methods) if ((m.access & Opcodes.ACC_SYNTHETIC) == 0 && !m.name.equals("<clinit>")) out.add(m.name + m.desc);
        }
        return out;
    }

    @Test
    void rowsAreTheDeclaredMembers() throws IOException {
        Map<String, TreeSet<String>> table = table();
        assertFalse(table.isEmpty());
        for (var e : table.entrySet()) assertEquals(declared(e.getKey()), e.getValue(), "rows of " + e.getKey());
    }
}
