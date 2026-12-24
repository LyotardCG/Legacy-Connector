package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.kylepitcock.legacyconnector.loader.shim.ClassInfo;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * {@code super(name, category, advancementId)} of a 1.12.2 add-on's class into 1.7.10 Botania's relic entry, whose only constructor of three
 * parameters takes an achievement where 1.12.2 took an advancement id: the call reaches that constructor and the differing argument is
 * converted at run time. A parent with a constructor of the mapped shape keeps it.
 */
class CrossVersionReshapedSuperTest {
    private static final String PARENT = "vazkii/botania/common/lexicon/RLexiconEntry";
    private static final String CATEGORY = "vazkii/botania/api/lexicon/LexiconCategory";
    private static final String RL_1122 = "legacyconnector/v1_12_2/net/minecraft/util/ResourceLocation";
    private static final String RL_1710 = "legacyconnector/v1_7_10/net/minecraft/util/ResourceLocation";
    private static final String ACHIEVEMENT_1710 = "legacyconnector/v1_7_10/net/minecraft/stats/Achievement";

    @TempDir
    Path dir;

    /** The parent with one constructor {@code (String, LexiconCategory, <third>)} per given third parameter descriptor. */
    private CrossVersionFit.Result fit(String... parentThirds) throws Exception {
        ClassNode parent = new ClassNode();
        parent.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, PARENT, null, "java/lang/Object", null);
        for (String third : parentThirds) {
            MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "(Ljava/lang/String;L" + CATEGORY + ";" + third + ")V", null, null);
            init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
            init.instructions.add(new InsnNode(Opcodes.RETURN));
            init.maxStack = 1;
            init.maxLocals = 5;
            parent.methods.add(init);
        }
        ClassWriter w = new ClassWriter(0);
        parent.accept(w);
        Path jar = dir.resolve("botania.jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new JarEntry(PARENT + ".class"));
            out.write(w.toByteArray());
            out.closeEntry();
        }
        Map<String, LegacyVersion> owners = new HashMap<>();
        owners.put(PARENT, LegacyVersion.V1_7_10);
        owners.put(CATEGORY, LegacyVersion.V1_7_10);
        String table = "api\t1.12.2\t" + PARENT + "\t1.7.10:botania\n";
        CrossFillTable fills = CrossFillTable.forFamily(LegacyVersion.V1_12_2, owners, new ByteArrayInputStream(table.getBytes(StandardCharsets.UTF_8)));
        return new CrossVersionFit.Result(Set.of(), owners, List.of(), Set.of(PARENT, CATEGORY), new CrossVersionFit.Classes(Map.of(PARENT, new LegacyJar(jar))),
                Map.of(LegacyVersion.V1_12_2, fills));
    }

    private static ClassNode entry() {
        ClassNode c = new ClassNode();
        c.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "addon/DreamEntry", null, PARENT, null);
        String desc = "(Ljava/lang/String;L" + CATEGORY + ";L" + RL_1122 + ";)V";
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", desc, null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, PARENT, "<init>", desc, false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        init.maxStack = 4;
        init.maxLocals = 4;
        c.methods.add(init);
        return c;
    }

    private static ShimIndex shim() {
        Map<String, ClassInfo> classes = new HashMap<>();
        for (String name : new String[] {RL_1122, RL_1710, ACHIEVEMENT_1710}) {
            ClassNode n = new ClassNode();
            n.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
            classes.put(name, ClassInfo.of(n));
        }
        return new ShimIndex(classes);
    }

    private static MethodInsnNode superCall(CrossVersionFit.Result fit) {
        ClassNode c = entry();
        Hierarchy hierarchy = new Hierarchy(shim(), CrossVersionReshapedSuperTest.class.getClassLoader(), Map.of(), LegacyVersion.V1_12_2);
        hierarchy.addLocal(ClassInfo.of(c));
        CrossVersionCalls.apply(c, LegacyVersion.V1_12_2, fit, hierarchy, hierarchy.shim(), (v, d) -> d);
        for (AbstractInsnNode insn : c.methods.getFirst().instructions) {
            if (insn instanceof MethodInsnNode mi && mi.name.equals("<init>") && mi.owner.endsWith(PARENT)) return mi;
        }
        throw new AssertionError("no super call");
    }

    @Test
    void anArgumentTheParentTakesAsAnotherGameTypeIsConverted() throws Exception {
        MethodInsnNode call = superCall(fit("Lnet/minecraft/stats/Achievement;"));
        assertEquals("(Ljava/lang/String;L" + CATEGORY + ";L" + ACHIEVEMENT_1710 + ";)V", call.desc);
        boolean converted = false;
        for (AbstractInsnNode p = call.getPrevious(); p != null; p = p.getPrevious()) {
            if (p instanceof LdcInsnNode ldc && ldc.cst.toString().contains(ACHIEVEMENT_1710)
                    && ldc.getNext() instanceof MethodInsnNode cv && cv.name.equals("convertExact")) converted = true;
        }
        assertTrue(converted, "the advancement id is converted to the achievement at run time, failing closed");
    }

    @Test
    void aParentWithTheMappedShapeKeepsIt() throws Exception {
        MethodInsnNode call = superCall(fit("Lnet/minecraft/util/ResourceLocation;"));
        assertEquals("(Ljava/lang/String;L" + CATEGORY + ";L" + RL_1710 + ";)V", call.desc);
    }

    /** The mapped shape, as the call stays when no constructor is chosen. */
    private static final String UNTOUCHED = "(Ljava/lang/String;L" + CATEGORY + ";L" + RL_1710 + ";)V";

    @Test
    void twoConstructorsOfThatArityLeaveTheCallUntouched() throws Exception {
        assertEquals(UNTOUCHED, superCall(fit("Lnet/minecraft/stats/Achievement;", "I")).desc,
                "even when only one of them fits, the choice is not the loader's");
        assertEquals(UNTOUCHED, superCall(fit("Lnet/minecraft/stats/Achievement;", "Lnet/minecraft/stats/StatBase;")).desc);
    }

    @Test
    void aDifferingParameterThatIsNoGameTypeOfBothVersionsLeavesTheCallUntouched() throws Exception {
        assertEquals(UNTOUCHED, superCall(fit("Ljava/lang/Integer;")).desc, "a plain Java type has no cross-version conversion");
        assertEquals(UNTOUCHED, superCall(fit("Lnet/minecraft/stats/StatBase;")).desc, "a game type the other version's shim lacks");
        assertEquals(UNTOUCHED, superCall(fit("I")).desc, "a primitive");
    }
}
