package org.kylebeep.legacyconnector.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A hook the layer reports as applied must count. An {@code S} row that names a call or field read in a method the layer puts back ({@code E} row) takes
 * redirects and value hooks too, so the put-back must use what that call answers. A row whose answer has no use says {@code inject}.
 */
class PutBackAnswersCountTest {
    private static final Path TABLE = Path.of("loader/src/main/resources/legacyconnector/forward/1.20.1/mixin-targets.tsv");

    /** The old method dropped the answer itself: Forge 1.20.1's ServerGamePacketListenerImpl.handleCustomPayload calls onCustomPayload as a statement. */
    private static final Set<String> UNREAD_THEN_TOO = Set.of("net/minecraft/server/network/ServerGamePacketListenerImpl.lc$unownedPayload");

    private static Map<String, MethodNode> putBacks() throws IOException {
        Map<String, MethodNode> out = new java.util.HashMap<>();
        for (String dir : System.getProperty("java.class.path").split(java.io.File.pathSeparator)) {
            Path mixins = Path.of(dir, "org/kylebeep/legacyconnector/mixin");
            if (!Files.isDirectory(mixins)) continue;
            try (var files = Files.walk(mixins)) {
                for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".class"))::iterator) {
                    ClassNode n = new ClassNode();
                    new ClassReader(Files.readAllBytes(p)).accept(n, 0);
                    for (String target : targets(n)) for (MethodNode m : n.methods) out.put(target + "." + m.name + m.desc, m);
                }
            }
        }
        return out;
    }

    private static List<String> targets(ClassNode n) {
        List<String> out = new ArrayList<>();
        for (List<AnnotationNode> l : java.util.Arrays.asList(n.invisibleAnnotations, n.visibleAnnotations)) {
            if (l == null) continue;
            for (AnnotationNode a : l) {
                if (!a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") || a.values == null) continue;
                for (Object v : a.values) if (v instanceof List<?> items) for (Object o : items) out.add(o instanceof Type t ? t.getInternalName() : String.valueOf(o).replace('.', '/'));
            }
        }
        return out;
    }

    /** The instruction after {@code in} drops its value, or stores it where nothing reads it. */
    private static boolean unread(MethodNode m, AbstractInsnNode in) {
        AbstractInsnNode next = in.getNext();
        while (next != null && (next.getOpcode() < 0 || next.getOpcode() == Opcodes.CHECKCAST)) next = next.getNext();
        if (next == null) return false;
        if (next.getOpcode() == Opcodes.POP || next.getOpcode() == Opcodes.POP2) return true;
        if (!(next instanceof VarInsnNode store) || store.getOpcode() < Opcodes.ISTORE) return false;
        for (AbstractInsnNode i : m.instructions) if (i instanceof VarInsnNode load && load.var == store.var && load.getOpcode() < Opcodes.ISTORE) return false;
        return true;
    }

    @Test
    void whatAHookAnswersIsRead() throws IOException {
        Map<String, MethodNode> methods = putBacks();
        assertTrue(methods.size() > 1000, "the layer's mixins are read: " + methods.size());
        Set<String> emulated = new HashSet<>();
        List<String[]> rows = new ArrayList<>();
        for (String line : Files.readAllLines(TABLE, StandardCharsets.UTF_8)) {
            String[] f = line.split("\t");
            if (f[0].equals("E")) emulated.add(f[1] + "." + f[2] + f[3].trim());
            if (f[0].equals("S") && f.length > 7) rows.add(f);
        }
        int read = 0;
        Set<String> wrong = new TreeSet<>();
        for (String[] f : rows) {
            String key = f[1] + "." + f[4] + f[5].trim();
            MethodNode m = methods.get(key);
            if (!emulated.contains(key) || m == null || f.length > 14 && f[14].contains("inject")) continue;
            for (AbstractInsnNode i : m.instructions) {
                String call = i instanceof MethodInsnNode c && Type.getReturnType(c.desc) != Type.VOID_TYPE ? "L" + c.owner + ";" + c.name + c.desc
                        : i instanceof FieldInsnNode c && (c.getOpcode() == Opcodes.GETFIELD || c.getOpcode() == Opcodes.GETSTATIC) ? "L" + c.owner + ";" + c.name + ":" + c.desc : null;
                if (!f[7].trim().equals(call)) continue;
                read++;
                if (unread(m, i) && !UNREAD_THEN_TOO.contains(f[1] + "." + f[4])) wrong.add(key + " drops " + call);
            }
        }
        assertTrue(read > 10, "points found in the put-backs: " + read);
        assertEquals(Set.of(), wrong);
    }

    /** 1.20.1's flying and walking evaluators asked getBlockPathType(mob, pos); the call the layer wraps for it is in 1.21.1's two methods. */
    @Test
    void thePathStartsAskThroughTheGamesOwnCall() throws IOException {
        for (String[] c : new String[][] {{"WalkNodeEvaluator", "getStartNode", "(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/pathfinder/Node;"},
                {"WalkNodeEvaluator", "canStartAt", "(Lnet/minecraft/core/BlockPos;)Z"}, {"FlyNodeEvaluator", "canStartAt", "(Lnet/minecraft/core/BlockPos;)Z"}}) {
            ClassNode n = new ClassNode();
            try (var in = PutBackAnswersCountTest.class.getResourceAsStream("/net/minecraft/world/level/pathfinder/" + c[0] + ".class")) {
                new ClassReader(in).accept(n, 0);
            }
            int calls = 0;
            for (MethodNode m : n.methods) {
                if (!m.name.equals(c[1]) || !m.desc.equals(c[2])) continue;
                for (AbstractInsnNode i : m.instructions)
                    if (i instanceof MethodInsnNode mi && mi.name.equals("getCachedPathType") && mi.owner.equals(n.name) && mi.desc.startsWith("(III)")) calls++;
            }
            assertEquals(1, calls, c[0] + "." + c[1]);
        }
    }
}
