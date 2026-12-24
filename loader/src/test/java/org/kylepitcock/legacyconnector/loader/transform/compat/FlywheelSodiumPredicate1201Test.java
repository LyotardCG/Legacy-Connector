package org.kylepitcock.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

class FlywheelSodiumPredicate1201Test implements Opcodes {
    private static final String OWNER = "dev/engine_room/flywheel/impl/compat/SodiumCompat$Internals";
    private static final String DESC = "(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;)Z";

    @Test
    void predicateIsTurnedAroundOnce() {
        ClassNode node = internals(OWNER);
        List<String> notes = new ArrayList<>();
        assertEquals(1, FlywheelSodiumPredicate1201.apply(node, notes));
        assertEquals(1, notes.size());
        assertEquals(0, FlywheelSodiumPredicate1201.apply(node, notes), "an inverted body no longer matches");
        int ifne = 0;
        for (var insn : node.methods.get(0).instructions) if (insn.getOpcode() == IFNE) ifne++;
        assertEquals(1, ifne);
        new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS) {
            @Override protected String getCommonSuperClass(String a, String b) { return "java/lang/Object"; }
        }.toByteArray();
    }

    @Test
    void invertedAnswerRunsAsNegation() throws Exception {
        // the same body shape over a stand-in helper, run on the JVM: true becomes false and the other way round
        ClassNode node = new ClassNode();
        node.visit(V21, ACC_PUBLIC, "lcfwtest/P", null, "java/lang/Object", null);
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "lambda$addPredicate$0", "(Z)Z", null, null);
        m.instructions.add(new VarInsnNode(ILOAD, 0));
        m.instructions.add(new InsnNode(IRETURN));
        node.methods.add(m);
        // swap in the real shape's tail, check by running the generated negation on a boolean
        ClassNode real = internals(OWNER);
        FlywheelSodiumPredicate1201.apply(real, new ArrayList<>());
        var tail = real.methods.get(0).instructions;
        m.instructions.clear();
        m.instructions.add(new VarInsnNode(ILOAD, 0));
        boolean afterCall = false;
        for (var insn : tail.toArray()) {
            if (insn instanceof MethodInsnNode) { afterCall = true; continue; }
            if (!afterCall) continue;
            tail.remove(insn);
            m.instructions.add(insn);
        }
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        node.accept(cw);
        Class<?> c = MethodHandles.lookup().defineHiddenClass(rename(cw.toByteArray()), true).lookupClass();
        Method neg = c.getDeclaredMethod("lambda$addPredicate$0", boolean.class);
        neg.setAccessible(true);
        assertFalse((Boolean) neg.invoke(null, true));
        assertTrue((Boolean) neg.invoke(null, false));
    }

    @Test
    void otherClassesAreLeftAlone() {
        assertEquals(0, FlywheelSodiumPredicate1201.apply(internals("example/Other"), new ArrayList<>()));
    }

    private static byte[] rename(byte[] bytes) {
        // defineHiddenClass needs the lookup's package
        ClassNode n = new ClassNode();
        new org.objectweb.asm.ClassReader(bytes).accept(n, 0);
        n.name = FlywheelSodiumPredicate1201Test.class.getPackageName().replace('.', '/') + "/NegationProbe";
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        n.accept(cw);
        return cw.toByteArray();
    }

    private static ClassNode internals(String name) {
        ClassNode node = new ClassNode();
        node.visit(V21, ACC_FINAL, name, null, "java/lang/Object", null);
        MethodNode m = new MethodNode(ACC_PRIVATE | ACC_STATIC | ACC_SYNTHETIC, "lambda$addPredicate$0", DESC, null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 2));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, "dev/engine_room/flywheel/lib/visualization/VisualizationHelper", "tryAddBlockEntity",
                "(Lnet/minecraft/world/level/block/entity/BlockEntity;)Z", false));
        m.instructions.add(new InsnNode(IRETURN));
        node.methods.add(m);
        return node;
    }
}
