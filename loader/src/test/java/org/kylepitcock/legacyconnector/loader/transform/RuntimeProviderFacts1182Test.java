package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * The mod set's run-time data generation facts read a jar with its own stage chain: a Forge 1.18.2 jar's data provider, built only in its
 * {@code GatherDataEvent} handler (Forge 40's {@code net.minecraftforge.forge.event.lifecycle} package), is no provider that run-time code builds. Read with
 * the 1.20.1 tables the handler looked like run-time code, the set kept the providers, and their translation fell back to shells that throw (lootr,
 * Spartan Weaponry, Sophisticated Backpacks: reported as losses and unresolved references).
 */
class RuntimeProviderFacts1182Test implements Opcodes {
    private static final String PROVIDER = "test/gen/TagGen";

    private static byte[] provider() {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(V17, ACC_PUBLIC, PROVIDER, null, "net/minecraft/data/tags/BlockTagsProvider", null);
        MethodVisitor m = cw.visitMethod(ACC_PUBLIC, "<init>", "(Lnet/minecraft/data/DataGenerator;)V", null, null);
        m.visitCode();
        m.visitVarInsn(ALOAD, 0);
        m.visitVarInsn(ALOAD, 1);
        m.visitMethodInsn(INVOKESPECIAL, "net/minecraft/data/tags/BlockTagsProvider", "<init>", "(Lnet/minecraft/data/DataGenerator;)V", false);
        m.visitInsn(RETURN);
        m.visitMaxs(2, 2);
        m.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static byte[] handler() {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(V17, ACC_PUBLIC, "test/gen/Gens", null, "java/lang/Object", null);
        MethodVisitor m = cw.visitMethod(ACC_PUBLIC | ACC_STATIC, "gatherData", "(Lnet/minecraftforge/forge/event/lifecycle/GatherDataEvent;)V", null, null);
        m.visitCode();
        m.visitTypeInsn(NEW, PROVIDER);
        m.visitInsn(DUP);
        m.visitInsn(ACONST_NULL);
        m.visitMethodInsn(INVOKESPECIAL, PROVIDER, "<init>", "(Lnet/minecraft/data/DataGenerator;)V", false);
        m.visitInsn(POP);
        m.visitInsn(RETURN);
        m.visitMaxs(3, 1);
        m.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static byte[] jarOf(Map<String, byte[]> entries) throws java.io.IOException {
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        try (java.util.zip.ZipOutputStream out = new java.util.zip.ZipOutputStream(bytes)) {
            for (var e : entries.entrySet()) {
                out.putNextEntry(new java.util.zip.ZipEntry(e.getKey()));
                out.write(e.getValue());
                out.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    @Test
    void aProviderBuiltOnlyInTheGatherDataHandlerOfA1182JarIsNotRunTimeBuilt(@TempDir Path dir) throws Exception {
        Path path = dir.resolve("gen.jar");
        Files.write(path, jarOf(Map.of(PROVIDER + ".class", provider(), "test/gen/Gens.class", handler())));
        LegacyJar jar = new LegacyJar(path);
        jar.version = LegacyVersion.V1_20_1;
        jar.sourceVersion = LegacyVersion.V1_18_2;

        List<String> facts = new Forge1201Transformer(new org.kylepitcock.legacyconnector.loader.shim.ShimIndex(new java.util.HashMap<>())).runtimeProviderFacts(jar);

        assertTrue(facts.stream().anyMatch(f -> f.startsWith("S " + PROVIDER)), "the provider is a data generation class: " + facts);
        assertFalse(facts.contains("N " + PROVIDER), "built only by the GatherDataEvent handler, so not by run-time code: " + facts);
    }
}
