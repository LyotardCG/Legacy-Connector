package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * A constructor or static initializer is never renamed: the member-table generator paired a no-arg {@code <init>} with {@code <clinit>} (both {@code ()V}),
 * and a call to {@code BoundingBox."<clinit>"} made the JVM reject the mod's class ("Bad method name"). 1.16's {@code new MutableBoundingBox()} reaches a helper.
 */
class InitializerRows1165Test implements Opcodes {
    private static final String BOX = "net/minecraft/world/level/levelgen/structure/BoundingBox";

    @Test
    void noStageRenamesAnInitializer() throws Exception {
        List<String> bad = new ArrayList<>();
        for (String v : new String[] {"1.16.5", "1.17.1", "1.18.2", "1.19.2", "1.20.1"}) {
            try (InputStream in = getClass().getResourceAsStream("/legacyconnector/forward/" + v + "/mc-members.tsv")) {
                if (in == null) continue;
                for (String l : new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().toList()) {
                    String[] f = l.split("\t");
                    if (l.startsWith("#") || f.length < 4) continue;
                    if (Mc1201Tables.isInitializer(f[1]) || Mc1201Tables.isInitializer(f[3])) bad.add(v + ": " + l);
                }
            }
        }
        assertTrue(bad.isEmpty(), "initializer rows: " + bad);
    }

    @Test
    void anEmptyBoundingBoxIsMadeByTheHelper() {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "test/SchematicWorld";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "box", "()L" + BOX + ";", null, null);
        m.instructions.add(new TypeInsnNode(NEW, BOX));
        m.instructions.add(new InsnNode(DUP));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, BOX, "<init>", "()V", false));
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource("1.16.5"));
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c) calls.add(c.owner + "." + c.name + c.desc);
        assertEquals(List.of("org/kylepitcock/legacyconnector/v1_16_5/migrate/Misc1165.emptyBox()L" + BOX + ";"), calls);
    }
}
