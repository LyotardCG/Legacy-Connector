package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LocalVariableNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Every S row of mixin-targets.tsv with a capture map (columns 8-10) against the 1.21.1 bytecode: the method of the row's new descriptor (or the M row's,
 * where one reshapes it) calls the new point once, and the locals live there, after the parameters in slot order, start with the row's types.
 */
class ScopedCaptures1201Test {
    @Test
    void eachCaptureMapNamesTheLocalsAtTheNewPoint() throws Exception {
        List<String[]> rows = new ArrayList<>();
        java.util.Map<String, String> reshaped = new java.util.HashMap<>();
        for (String l : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.20.1/mixin-targets.tsv"))) {
            String[] f = l.split("\t");
            // a row to HEAD keeps its guard in column 9 and makes the locals from the parameters (TargetRemap.Scoped.fromParams): no locals to check
            if (l.startsWith("S\t") && f.length > 10 && !f[9].isBlank() && !"HEAD".equals(f[7].trim())) rows.add(f);
            if (l.startsWith("M\t") && f.length > 4) reshaped.put(f[1] + "." + f[2] + f[3], f[4]);
        }
        assertFalse(rows.isEmpty());
        for (String[] row : rows) {
            String owner = row[1], name = row[4], desc = reshaped.getOrDefault(owner + "." + row[4] + row[5], row[5]);
            ClassNode node = new ClassNode();
            try (InputStream in = ScopedCaptures1201Test.class.getClassLoader().getResourceAsStream(owner + ".class")) {
                assertNotNull(in, owner);
                new ClassReader(in).accept(node, 0);
            }
            MethodNode m = node.methods.stream().filter(x -> x.name.equals(name) && x.desc.equals(desc)).findFirst().orElse(null);
            assertNotNull(m, owner + "." + name + desc);
            String at = row[7];
            String callOwner = at.substring(1, at.indexOf(';')), callName = at.substring(at.indexOf(';') + 1, at.indexOf('(')), callDesc = at.substring(at.indexOf('('));
            List<Integer> calls = new ArrayList<>();
            for (int i = 0; i < m.instructions.size(); i++) {
                if (m.instructions.get(i) instanceof MethodInsnNode c && c.owner.equals(callOwner) && c.name.equals(callName) && c.desc.equals(callDesc)) calls.add(i);
            }
            assertEquals("-".equals(row[8]) ? 1 : calls.size(), calls.size(), at + " calls in " + name + " (no ordinal: exactly one)");
            int call = calls.get("-".equals(row[8]) || row[8].isBlank() ? 0 : Integer.parseInt(row[8]));
            int first = (m.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
            for (Type t : Type.getArgumentTypes(m.desc)) first += t.getSize();
            List<LocalVariableNode> live = new ArrayList<>();
            assertNotNull(m.localVariables, owner + "." + name + " local variable table");
            for (LocalVariableNode v : m.localVariables) {
                int start = m.instructions.indexOf(v.start), end = m.instructions.indexOf(v.end);
                if (v.index >= first && start <= call && call < end) live.add(v);
            }
            live.sort(java.util.Comparator.comparingInt(v -> v.index));
            Type[] want = Type.getArgumentTypes(row[9]);
            for (int i = 0; i < want.length; i++) {
                assertEquals(want[i].getDescriptor(), i < live.size() ? live.get(i).desc : "(none)", owner + "." + name + " local " + i + " at " + at);
            }
            for (String k : row[10].split(",")) {
                int i = Integer.parseInt(k.trim());
                assertFalse(i < 0 || i >= want.length, "capture index " + i);
            }
        }
    }
}
