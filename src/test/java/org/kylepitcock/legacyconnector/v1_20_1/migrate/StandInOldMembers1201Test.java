package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * {@code forward/1.20.1/stand-in-old-members.tsv}: the members a stand-in keeps from the old superclass of the class it stands in for. The loader adds the
 * stand-in to a mod's accessor mixin of that superclass when the accessor reaches only these (it cannot read the layer's classes while it translates), so
 * every row must be an instance member the compiled stand-in declares: Mixin refuses an accessor of a member the target lacks at boot.
 */
class StandInOldMembers1201Test {
    @Test
    void everyRowIsADeclaredInstanceMember() throws IOException {
        List<String[]> rows = new ArrayList<>();
        try (InputStream in = getClass().getResourceAsStream("/legacyconnector/forward/1.20.1/stand-in-old-members.tsv")) {
            assertNotNull(in, "stand-in-old-members.tsv is on the test class path");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null; ) if (!line.isBlank() && !line.startsWith("#")) rows.add(line.split("\t"));
        }
        assertFalse(rows.isEmpty());
        for (String[] row : rows) {
            TreeSet<String> declared = new TreeSet<>();
            try (InputStream in = getClass().getResourceAsStream("/" + row[0] + ".class")) {
                assertNotNull(in, row[0] + " is compiled");
                ClassNode n = new ClassNode();
                new ClassReader(in).accept(n, ClassReader.SKIP_CODE);
                for (FieldNode f : n.fields) if ((f.access & (Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC)) == 0) declared.add(f.name + ":" + f.desc);
                for (MethodNode m : n.methods) if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC)) == 0) declared.add(m.name + m.desc);
            }
            assertTrue(declared.contains(row[2]), row[0] + " declares " + row[2] + " (old member of " + row[1] + ")");
        }
    }
}
