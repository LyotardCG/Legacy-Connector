package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicVerifier;

/** Every translated class is written with the maxima its instructions need, whichever pass inserted them. */
class MethodMaximumsTest implements Opcodes {
    @TempDir Path temp;

    private static ClassNode type(String name, MethodNode... methods) {
        ClassNode node = new ClassNode();
        node.visit(V1_6, ACC_PUBLIC, name, null, "java/lang/Object", null);
        node.methods.addAll(List.of(methods));
        return node;
    }

    private static MethodNode method(String desc, int stack, int locals, Consumer<MethodNode> code) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "run", desc, null, null);
        code.accept(m);
        m.visitMaxs(stack, locals);
        return m;
    }

    private static void verify(ClassNode node) throws AnalyzerException {
        for (MethodNode m : node.methods) new Analyzer<>(new BasicVerifier()).analyze(node.name, m);
    }

    /** The class a pass changed does not verify with the old maxima, and does after the shared step. */
    private static void raisedAndValid(ClassNode node) throws AnalyzerException {
        assertThrows(AnalyzerException.class, () -> verify(node), "the pass left the maxima too small");
        assertTrue(MethodMaximums.raise(node) > 0);
        verify(node);
        assertEquals(0, MethodMaximums.raise(node), "nothing left to raise");
    }

    /** The same numbers as ASM's own computation over real classes (all of javac's instruction shapes in this loader and in ASM). */
    @Test
    void agreesWithAsmOnRealClasses() throws Exception {
        List<byte[]> classes = new ArrayList<>();
        collect(MethodMaximums.class, classes);
        collect(ClassReader.class, classes);
        assertTrue(classes.size() > 200, "classes read: " + classes.size());
        int methods = 0;
        for (byte[] bytes : classes) {
            ClassWriter computing = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            new ClassReader(bytes).accept(computing, 0);
            ClassNode expected = new ClassNode(), actual = new ClassNode();
            new ClassReader(computing.toByteArray()).accept(expected, 0);
            new ClassReader(bytes).accept(actual, 0);
            for (MethodNode m : actual.methods) m.maxStack = m.maxLocals = 0;
            MethodMaximums.raise(actual);
            for (int i = 0; i < actual.methods.size(); i++) {
                MethodNode a = actual.methods.get(i), e = expected.methods.get(i);
                if (a.instructions.size() == 0) continue;
                String at = actual.name + "." + a.name + a.desc;
                assertEquals(e.maxStack, a.maxStack, "stack of " + at);
                assertEquals(e.maxLocals, a.maxLocals, "locals of " + at);
                methods++;
            }
        }
        assertTrue(methods > 2000, "methods compared: " + methods);
    }

    private static void collect(Class<?> of, List<byte[]> out) throws Exception {
        Path root = Path.of(of.getProtectionDomain().getCodeSource().getLocation().toURI());
        if (Files.isDirectory(root)) {
            try (var files = Files.walk(root)) {
                for (Path p : files.filter(f -> f.toString().endsWith(".class")).toList()) out.add(Files.readAllBytes(p));
            }
            return;
        }
        try (JarFile jar = new JarFile(root.toFile())) {
            for (JarEntry e : jar.stream().filter(x -> x.getName().endsWith(".class") && !x.getName().endsWith("module-info.class")).toList()) {
                out.add(jar.getInputStream(e).readAllBytes());
            }
        }
    }

    @Test
    void largerMaximaStay() {
        MethodNode m = method("()V", 9, 7, c -> c.visitInsn(RETURN));
        assertFalse(MethodMaximums.raise(m));
        assertEquals(9, m.maxStack);
        assertEquals(7, m.maxLocals);
    }

    @Test
    void unreachableCodeCountsFromItsFrame() {
        MethodNode m = method("()V", 0, 0, c -> {
            c.visitInsn(RETURN);
            c.visitFrame(F_FULL, 0, new Object[0], 2, new Object[] {LONG, INTEGER});
            c.visitInsn(ICONST_0);
            c.visitInsn(ATHROW);
        });
        assertTrue(MethodMaximums.raise(m));
        assertEquals(4, m.maxStack);
    }

    @Test
    void subroutinesOfOldClassesCount() {
        MethodNode m = method("()V", 0, 0, c -> {
            Label sub = new Label();
            c.visitInsn(ICONST_0);
            c.visitJumpInsn(JSR, sub);
            c.visitInsn(POP);
            c.visitInsn(RETURN);
            c.visitLabel(sub);
            c.visitVarInsn(ASTORE, 3);
            c.visitVarInsn(RET, 3);
        });
        assertTrue(MethodMaximums.raise(m));
        assertEquals(2, m.maxStack);
        assertEquals(4, m.maxLocals);
    }

    @Test
    void theClientClassGuardFits() throws Exception {
        String prefix = LegacyVersion.V1_7_10.linkPrefix(), minecraft = prefix + "net/minecraft/client/Minecraft";
        ClassNode node = type("t/Dir", method("()V", 1, 1, c -> {
            Label start = new Label(), end = new Label(), handler = new Label();
            c.visitTryCatchBlock(start, end, handler, "java/lang/NoClassDefFoundError");
            c.visitInsn(ICONST_0);
            c.visitLabel(start);
            c.visitMethodInsn(INVOKESTATIC, minecraft, "tick", "()V", false);
            c.visitLabel(end);
            c.visitInsn(POP);
            c.visitInsn(RETURN);
            c.visitLabel(handler);
            c.visitInsn(POP);
            c.visitInsn(RETURN);
        }));
        assertEquals(1, ClientClassGuard.apply(node, prefix, "SERVER"));
        raisedAndValid(node);
    }

    @Test
    void theOptiFineProbeFits() throws Exception {
        ClassNode node = type("t/Shaders", method("()Ljava/lang/Class;", 1, 0, c -> {
            c.visitLdcInsn("net.optifine.shaders.Shaders");
            c.visitMethodInsn(INVOKESTATIC, "java/lang/Class", "forName", "(Ljava/lang/String;)Ljava/lang/Class;", false);
            c.visitInsn(ARETURN);
        }));
        assertEquals(1, OptiFineShaderProbes.apply(node));
        raisedAndValid(node);
    }

    @Test
    void aCaughtOpenGlCallFits() throws Exception {
        ClassNode node = type("t/Draw", method("(I)I", 1, 1, c -> {
            c.visitVarInsn(ILOAD, 0);
            c.visitMethodInsn(INVOKESTATIC, "org/lwjgl/opengl/GL11", "glRenderMode", "(I)I", false);
            c.visitInsn(IRETURN);
        }));
        assertEquals(1, GlRemoved1165Pass.apply(node));
        raisedAndValid(node);
    }

    @Test
    void aForeignMixinReferenceFits() throws Exception {
        ClassNode node = type("t/SomeMixin", method("()I", 1, 0, c -> {
            c.visitFieldInsn(GETSTATIC, "other/mixin/Holder", "VALUE", "I");
            c.visitInsn(IRETURN);
        }));
        node.invisibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;")));
        assertEquals(1, ForeignMixinRef1201.apply(node, java.util.Set.of(), java.util.Set.of(), n -> false));
        raisedAndValid(node);
    }

    @Test
    void aGenericEventGuardFits() throws Exception {
        MethodNode m = method("(Lt/Event;)V", 0, 1, c -> c.visitInsn(RETURN));
        m.signature = "(Lt/Event<Lt/Target;>;)V";
        m.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode(GenericEventGuards1201.SUBSCRIBE)));
        ClassNode node = type("t/Events", m);
        assertEquals(1, GenericEventGuards1201.apply(node));
        raisedAndValid(node);
    }

    /** The step sits in front of the writer of every lane: a method whose maxima are too small comes out right. */
    @Test
    void everyLaneWritesRaisedMaxima() throws Exception {
        for (LegacyVersion version : List.of(LegacyVersion.V1_7_10, LegacyVersion.V1_12_2, LegacyVersion.VB1_7_3, LegacyVersion.V1_20_1)) {
            ClassWriter w = new ClassWriter(0);
            type("fixture/Short", method("(I)I", 0, 1, c -> {
                c.visitVarInsn(ILOAD, 0);
                c.visitInsn(ICONST_1);
                c.visitInsn(IADD);
                c.visitInsn(IRETURN);
            })).accept(w);
            Path in = temp.resolve(version + ".jar"), out = temp.resolve(version + "-out.jar");
            try (var jar = new JarOutputStream(Files.newOutputStream(in))) {
                jar.putNextEntry(new JarEntry("fixture/Short.class"));
                jar.write(w.toByteArray());
                jar.closeEntry();
            }
            LegacyJar legacy = new LegacyJar(in);
            legacy.version = version;
            new LegacyJarTransformer(new ShimIndex(Map.of()), getClass().getClassLoader()).transform(legacy, out, Map.of());
            try (JarFile jar = new JarFile(out.toFile())) {
                ClassNode node = new ClassNode();
                new ClassReader(jar.getInputStream(jar.getJarEntry("fixture/Short.class"))).accept(node, 0);
                assertEquals(2, node.methods.get(0).maxStack, version.toString());
                verify(node);
            }
        }
    }
}
