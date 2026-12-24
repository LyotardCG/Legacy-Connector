package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SimpleVerifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every C row of mixin-targets.tsv (a mixin method moved to another class) against the 1.21.1 bytecode: the new method exists once and stores the row's
 * local type exactly once, so a retargeted {@code @ModifyVariable} of that type cannot hook another local.
 */
class MovedMixinTargets1201Test {
    @Test
    void eachMovedMethodStoresItsLocalTypeOnce() throws Exception {
        List<String[]> rows = new ArrayList<>();
        java.util.Map<String, String> reshaped = new java.util.HashMap<>();
        for (String l : Files.readAllLines(Path.of("loader/src/main/resources/legacyconnector/forward/1.20.1/mixin-targets.tsv"))) {
            if (l.startsWith("C\t")) rows.add(l.split("\t"));
            String[] f = l.split("\t");
            if (l.startsWith("M\t") && f.length > 4) reshaped.put(f[1] + "." + f[2] + f[3], f[4]);
        }
        assertFalse(rows.isEmpty());
        for (String[] row : rows) {
            // a row of one overload (name(desc)) names the method of that descriptor
            int paren = row[2].indexOf('(');
            String owner = row[3], type = row[4], name = row.length > 5 && !row[5].isBlank() ? row[5] : paren < 0 ? row[2] : row[2].substring(0, paren);
            // the overload keeps its old descriptor on the new owner, where an M row of that owner gives the 1.21.1 one (NbtUtils.update -> DataFixTypes.update)
            String desc = paren < 0 ? null : reshaped.getOrDefault(owner + "." + name + row[2].substring(paren), row[2].substring(paren));
            ClassNode node = new ClassNode();
            try (InputStream in = MovedMixinTargets1201Test.class.getClassLoader().getResourceAsStream(owner + ".class")) {
                assertNotNull(in, owner);
                new ClassReader(in).accept(node, 0);
            }
            // this=Class.method: a static (Object) -> old owner helper of the migrate package
            String receiver = row.length > 6 ? java.util.Arrays.stream(row[6].split(",")).filter(f -> f.startsWith("this=")).map(f -> f.substring(5)).findFirst().orElse(null) : null;
            if (receiver != null) {
                String helperOwner = "org/kylepitcock/legacyconnector/v1_20_1/migrate/" + receiver.substring(0, receiver.lastIndexOf('.'));
                String helperName = receiver.substring(receiver.lastIndexOf('.') + 1);
                ClassNode helper = new ClassNode();
                try (InputStream in = MovedMixinTargets1201Test.class.getClassLoader().getResourceAsStream(helperOwner + ".class")) {
                    assertNotNull(in, helperOwner);
                    new ClassReader(in).accept(helper, ClassReader.SKIP_CODE);
                }
                assertTrue(helper.methods.stream().anyMatch(m -> m.name.equals(helperName) && (m.access & Opcodes.ACC_STATIC) != 0
                        && m.desc.equals("(Ljava/lang/Object;)L" + row[1] + ";")), receiver + " is a static (Object) -> " + row[1] + " helper");
            }
            List<MethodNode> methods = node.methods.stream().filter(m -> m.name.equals(name) && (desc == null || m.desc.equals(desc))).toList();
            // a constructor row: the injector keeps the old descriptor, and the class's M row picks the one constructor (no local to reach: "-")
            if (name.equals("<init>")) {
                assertFalse(methods.isEmpty(), owner + " constructors");
                assertEquals("-", type, owner + ".<init> rows store no local");
                continue;
            }
            assertEquals(1, methods.size(), owner + "." + name + (desc == null ? "" : desc) + " methods");
            MethodNode m = methods.get(0);
            if (type.equals("=")) {
                // the body moved unchanged: every call or field access on the old class is on this and follows to the new owner (Mixin1201.moveAtOwners)
                for (AbstractInsnNode insn : m.instructions) {
                    String o = insn instanceof org.objectweb.asm.tree.MethodInsnNode c ? c.owner : insn instanceof org.objectweb.asm.tree.FieldInsnNode f ? f.owner : null;
                    assertFalse(row[1].equals(o), owner + "." + name + " still names " + row[1] + ": its @At owners would not all move");
                }
                continue;
            }
            if (type.equals("-")) continue;   // no local a @ModifyVariable may reach: such mixins are left out, not retargeted
            Frame<BasicValue>[] frames = new Analyzer<>(new SimpleVerifier()).analyze(owner, m);
            // several types (Type+Type): each stored once
            for (String one : type.split("\\+")) {
                int stores = 0;
                for (int i = 0; i < m.instructions.size(); i++) {
                    AbstractInsnNode insn = m.instructions.get(i);
                    if (!(insn instanceof VarInsnNode v) || v.getOpcode() != Opcodes.ASTORE || frames[i] == null) continue;
                    Type stored = frames[i].getStack(frames[i].getStackSize() - 1).getType();
                    if (stored != null && stored.getDescriptor().equals(one)) stores++;
                }
                assertEquals(1, stores, owner + "." + name + " stores of " + one);
            }
        }
    }
}
