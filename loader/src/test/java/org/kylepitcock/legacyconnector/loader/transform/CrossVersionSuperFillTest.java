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
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * {@code super(spark)} of a 1.12.2 add-on's class into 1.7.10 Botania's {@code WrappedInventoryBase}, which has only a no-argument constructor:
 * with an {@code <init>} fill the no-argument constructor runs and the fill's {@code superInit(this, spark)} gets the argument.
 */
class CrossVersionSuperFillTest {
    private static final String PARENT = "vazkii/botania/common/integration/corporea/WrappedInventoryBase";
    private static final String SPARK = "vazkii/botania/api/corporea/ICorporeaSpark";

    @TempDir
    Path dir;

    private CrossVersionFit.Result fit(boolean filled) throws Exception {
        ClassNode parent = new ClassNode();
        parent.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, PARENT, null, "java/lang/Object", null);
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        init.maxStack = 1;
        init.maxLocals = 1;
        parent.methods.add(init);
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
        owners.put(SPARK, LegacyVersion.V1_7_10);
        String table = "api\t1.12.2\t" + PARENT + "\t1.7.10:botania\n" + (filled ? "members\t" + PARENT + "\tfill/BotaniaFills\t<init>\n" : "");
        CrossFillTable fills = CrossFillTable.forFamily(LegacyVersion.V1_12_2, owners,
                new ByteArrayInputStream(table.getBytes(StandardCharsets.UTF_8)));
        return new CrossVersionFit.Result(Set.of(), owners, List.of(), Set.of(PARENT, SPARK), new CrossVersionFit.Classes(Map.of(PARENT, new LegacyJar(jar))),
                Map.of(LegacyVersion.V1_12_2, fills));
    }

    private static ClassNode wrapper() {
        ClassNode c = new ClassNode();
        c.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "addon/LyingWrappedInventory", null, PARENT, null);
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "(L" + SPARK + ";)V", null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, PARENT, "<init>", "(L" + SPARK + ";)V", false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        init.maxStack = 2;
        init.maxLocals = 2;
        c.methods.add(init);
        return c;
    }

    private static ClassNode translate(ClassNode c, CrossVersionFit.Result fit) {
        Hierarchy hierarchy = new Hierarchy(new ShimIndex(new HashMap<String, ClassInfo>()), CrossVersionSuperFillTest.class.getClassLoader(), Map.of(),
                LegacyVersion.V1_12_2);
        hierarchy.addLocal(ClassInfo.of(c));
        CrossVersionCalls.apply(c, LegacyVersion.V1_12_2, fit, hierarchy, hierarchy.shim(), (v, d) -> d);
        return c;
    }

    @Test
    void aMissingSuperConstructorWithAFillRunsTheNoArgumentOneThenTheFill() throws Exception {
        ClassNode c = translate(wrapper(), fit(true));
        MethodInsnNode superCall = null;
        InvokeDynamicInsnNode fill = null;
        for (AbstractInsnNode insn : c.methods.getFirst().instructions) {
            if (insn instanceof MethodInsnNode mi && mi.name.equals("<init>")) superCall = mi;
            if (insn instanceof InvokeDynamicInsnNode indy) fill = indy;
        }
        assertEquals("()V", superCall.desc, "the parent's no-argument constructor runs");
        assertTrue(fill != null && fill.bsmArgs[1].equals("<init>") && ((Integer) fill.bsmArgs[2] & 255) == CrossVersionCalls.SPECIAL,
                "then the fill's superInit gets the arguments");
        assertEquals("(Laddon/LyingWrappedInventory;L" + SPARK + ";)V", fill.desc);
    }

    @Test
    void withoutAFillTheSuperCallStaysAsWritten() throws Exception {
        ClassNode c = translate(wrapper(), fit(false));
        for (AbstractInsnNode insn : c.methods.getFirst().instructions) {
            if (insn instanceof MethodInsnNode mi && mi.name.equals("<init>")) assertEquals("(L" + SPARK + ";)V", mi.desc);
        }
    }
}
