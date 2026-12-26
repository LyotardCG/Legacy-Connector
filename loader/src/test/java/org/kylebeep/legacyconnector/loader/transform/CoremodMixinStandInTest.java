package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** A 1.12.2 coremod plugin that starts Mixin itself while no jar brings a Mixin: its transformers are applied all the same (#730). */
class CoremodMixinStandInTest {
    private static final String ASM = "org/spongepowered/asm/";

    private static MethodVisitor method(ClassWriter w, String name, String desc) {
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, name, desc, null, null);
        m.visitCode();
        return m;
    }

    private static ClassWriter type(String name, String itf) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", new String[] {itf});
        MethodVisitor init = method(w, "<init>", "()V");
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(0, 0);
        init.visitEnd();
        return w;
    }

    private static byte[] plugin() {
        ClassWriter w = type("my/Plugin", "net/minecraftforge/fml/relauncher/IFMLLoadingPlugin");
        MethodVisitor names = method(w, "getASMTransformerClass", "()[Ljava/lang/String;");
        names.visitInsn(Opcodes.ICONST_1);
        names.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/String");
        names.visitInsn(Opcodes.DUP);
        names.visitInsn(Opcodes.ICONST_0);
        names.visitLdcInsn("my.Transformer");
        names.visitInsn(Opcodes.AASTORE);
        names.visitInsn(Opcodes.ARETURN);
        names.visitMaxs(0, 0);
        names.visitEnd();
        for (String none : List.of("getModContainerClass", "getSetupClass", "getAccessTransformerClass")) {
            MethodVisitor m = method(w, none, "()Ljava/lang/String;");
            m.visitInsn(Opcodes.ACONST_NULL);
            m.visitInsn(Opcodes.ARETURN);
            m.visitMaxs(0, 0);
            m.visitEnd();
        }
        MethodVisitor data = method(w, "injectData", "(Ljava/util/Map;)V");
        data.visitFieldInsn(Opcodes.GETSTATIC, ASM + "launch/GlobalProperties$Keys", "INIT", "L" + ASM + "launch/GlobalProperties$Keys;");
        data.visitMethodInsn(Opcodes.INVOKESTATIC, ASM + "launch/GlobalProperties", "get", "(L" + ASM + "launch/GlobalProperties$Keys;)Ljava/lang/Object;", false);
        data.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Object", "toString", "()Ljava/lang/String;", false); // Mixin counts as started
        data.visitInsn(Opcodes.POP);
        data.visitMethodInsn(Opcodes.INVOKESTATIC, ASM + "launch/MixinBootstrap", "init", "()V", false);
        data.visitMethodInsn(Opcodes.INVOKESTATIC, ASM + "mixin/MixinEnvironment", "getDefaultEnvironment", "()L" + ASM + "mixin/MixinEnvironment;", false);
        data.visitLdcInsn("searge");
        data.visitMethodInsn(Opcodes.INVOKEVIRTUAL, ASM + "mixin/MixinEnvironment", "setObfuscationContext", "(Ljava/lang/String;)V", false);
        data.visitLdcInsn("mixins.my.json");
        data.visitMethodInsn(Opcodes.INVOKESTATIC, ASM + "mixin/Mixins", "addConfiguration", "(Ljava/lang/String;)V", false);
        data.visitInsn(Opcodes.RETURN);
        data.visitMaxs(0, 0);
        data.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static byte[] transformer() {
        ClassWriter w = type("my/Transformer", "net/minecraft/launchwrapper/IClassTransformer");
        MethodVisitor m = method(w, "transform", "(Ljava/lang/String;Ljava/lang/String;[B)[B");
        m.visitVarInsn(Opcodes.ALOAD, 3);
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void thePluginRunsAndItsTransformerIsUsed(@TempDir(cleanup = CleanupMode.NEVER) Path dir) throws Exception {
        Path file = dir.resolve("my.jar");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(file))) {
            zip.putNextEntry(new ZipEntry("my/Plugin.class"));
            zip.write(plugin());
            zip.putNextEntry(new ZipEntry("my/Transformer.class"));
            zip.write(transformer());
        }
        LegacyJar jar = new LegacyJar(file);
        jar.version = LegacyVersion.V1_12_2;
        jar.coreModClass = "my.Plugin";
        Path cache = Files.createDirectories(dir.resolve("cache"));
        assertFalse(LegacyCoreModTransformers.load(List.of(jar), cache, dir, "CLIENT", null, LegacyVersion.V1_12_2).isEmpty());
    }

    @Test
    void inTheGameThePluginDoesNotChangeTheSharedEnvironment() {
        ClassNode node = new ClassNode();
        new org.objectweb.asm.ClassReader(plugin()).accept(node, 0);
        LegacyMixinConfigs.redirectRegistration(node);
        int calls = 0;
        for (var m : node.methods) for (var in : m.instructions) {
            if (!(in instanceof MethodInsnNode call) || !call.name.equals("setObfuscationContext")) continue;
            calls++;
            assertEquals(Opcodes.INVOKESTATIC, call.getOpcode());
            assertTrue(call.owner.endsWith("LegacyMixinRegistration"));
            assertEquals("(L" + ASM + "mixin/MixinEnvironment;Ljava/lang/String;)V", call.desc);
        }
        assertEquals(1, calls);
    }
}
