package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A mod's own {@code @Cancelable} event of an older source (1.19.2, 1.18.2, 1.16.5) through the whole jar translation (forward stages, the class remap,
 * then the Forge API pass): the class implements NeoForge's {@code ICancellableEvent} and a handler's {@code setCanceled(true)} reaches the cancel
 * helper, which cancels through that interface. The Forge API pass runs after the remap, which renames the annotation too (both names are accepted).
 */
class CancelableOlderSourcesTest {
    private static final String EVENT = "net/minecraftforge/eventbus/api/Event";
    private static final String CANCELABLE = "Lnet/minecraftforge/eventbus/api/Cancelable;";
    private static final String CANCELLABLE_EVENT = "net/neoforged/bus/api/ICancellableEvent";

    private static byte[] bytes(ClassNode n) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        n.accept(w);
        return w.toByteArray();
    }

    private static ClassNode cls(String name, String superName) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = name;
        n.superName = superName;
        return n;
    }

    private static ClassNode read(JarFile jar, String name) throws Exception {
        JarEntry e = jar.getJarEntry(name + ".class");
        assertTrue(e != null, name);
        ClassNode n = new ClassNode();
        try (var in = jar.getInputStream(e)) {
            new ClassReader(in.readAllBytes()).accept(n, 0);
        }
        return n;
    }

    @ParameterizedTest
    @EnumSource(value = LegacyVersion.class, names = {"V1_19_2", "V1_18_2", "V1_16_5"})
    void aModsCancelableEventIsCancellableAfterTheWholeChain(LegacyVersion source, @TempDir Path dir) throws Exception {
        ClassNode event = cls("x/CapeEvent", EVENT);
        event.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode(CANCELABLE)));
        ClassNode handler = cls("x/Handler", "java/lang/Object");
        MethodNode h = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "onCape", "(Lx/CapeEvent;)V", null, null);
        h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        h.instructions.add(new InsnNode(Opcodes.ICONST_1));
        h.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "x/CapeEvent", "setCanceled", "(Z)V", false));
        h.instructions.add(new InsnNode(Opcodes.RETURN));
        handler.methods.add(h);
        Map<String, byte[]> classes = new LinkedHashMap<>();
        // a game annotation names its elements by SRG id in a mod's jar (1.17 on; 1.16.5 ids are others)
        MethodNode tests = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "before", "()V", null, null);
        tests.instructions.add(new InsnNode(Opcodes.RETURN));
        tests.visitAnnotation("Lnet/minecraft/gametest/framework/BeforeBatch;", true).visit("m_177037_", "batch1");
        handler.methods.add(tests);
        classes.put(event.name, bytes(event));
        classes.put(handler.name, bytes(handler));
        Path input = dir.resolve("in.jar");
        try (var out = new JarOutputStream(Files.newOutputStream(input))) {
            for (var e : classes.entrySet()) {
                out.putNextEntry(new JarEntry(e.getKey() + ".class"));
                out.write(e.getValue());
            }
        }
        LegacyJar legacy = new LegacyJar(input);
        legacy.version = LegacyVersion.V1_20_1;
        legacy.sourceVersion = source;
        Forge1201Transformer t = new Forge1201Transformer(ShimIndex.empty());
        t.useSourceOf(legacy);
        Path output = dir.resolve("out.jar");
        var result = t.transform(legacy, output, Map.of());
        try (var jar = new JarFile(output.toFile())) {
            ClassNode e = read(jar, "x/CapeEvent");
            assertTrue(e.interfaces.contains(CANCELLABLE_EVENT), source + ": " + e.interfaces + " " + result.notes);
            MethodNode m = read(jar, "x/Handler").methods.stream().filter(x -> x.name.equals("onCape")).findFirst().orElseThrow();
            if (source != LegacyVersion.V1_16_5) assertEquals(java.util.List.of("batch", "batch1"), read(jar, "x/Handler").methods.stream().filter(x -> x.name.equals("before")).findFirst().orElseThrow()
                    .visibleAnnotations.get(0).values, String.valueOf(source));
            boolean cancels = false;
            for (var in : m.instructions) {
                if (!(in instanceof MethodInsnNode c)) continue;
                assertFalse(c.owner.endsWith("SoftLink1201Runtime"), source + ": the cancel call is no stand-in");
                // ForgeApi1201.eventSetCanceled(Object, boolean) cancels through ICancellableEvent; a call left on the class links to its default
                if (c.name.equals("eventSetCanceled") || c.name.equals("setCanceled") && c.desc.equals("(Z)V")) cancels = true;
            }
            assertTrue(cancels, source + ": setCanceled reaches the cancel flag: " + result.notes);
        }
    }
}
