package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylepitcock.legacyconnector.loader.meta.ModMetadataGenerator;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/** A coremod jar without {@code @Mod} whose plugin names a {@code DummyModContainer} with a constant id is listed as that mod. */
class CoreModContainersTest {
    private static final String PLUGIN = "test/core/Plugin";
    private static final String CONTAINER = "test/core/Container";
    private static final String META = "cpw/mods/fml/common/ModMetadata";

    @TempDir
    Path dir;

    /** {@code getModContainerClass()} returns {@code containerName} as a constant, or reads a field when it is null. */
    private static byte[] plugin(String containerName) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, PLUGIN, null, "java/lang/Object", new String[] {"cpw/mods/fml/relauncher/IFMLLoadingPlugin"});
        if (containerName == null) cw.visitField(Opcodes.ACC_STATIC, "name", "Ljava/lang/String;", null, null).visitEnd();
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "getModContainerClass", "()Ljava/lang/String;", null, null);
        mv.visitCode();
        if (containerName == null) mv.visitFieldInsn(Opcodes.GETSTATIC, PLUGIN, "name", "Ljava/lang/String;");
        else mv.visitLdcInsn(containerName);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    /** A container that builds its metadata in a static helper (as Player API does); the version comes from a field, not a constant. */
    private static byte[] container(String superName, String modId) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, CONTAINER, null, superName, null);
        MethodVisitor init = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitCode();
        init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESTATIC, CONTAINER, "createMetadata", "()L" + META + ";", false);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, superName, "<init>", "(L" + META + ";)V", false);
        init.visitInsn(Opcodes.RETURN);
        init.visitMaxs(0, 0);
        init.visitEnd();
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "createMetadata", "()L" + META + ";", null, null);
        mv.visitCode();
        mv.visitTypeInsn(Opcodes.NEW, META);
        mv.visitInsn(Opcodes.DUP);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, META, "<init>", "()V", false);
        mv.visitVarInsn(Opcodes.ASTORE, 0);
        if (modId != null) {
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitLdcInsn(modId);
            mv.visitFieldInsn(Opcodes.PUTFIELD, META, "modId", "Ljava/lang/String;");
        }
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitLdcInsn("Test Core");
        mv.visitFieldInsn(Opcodes.PUTFIELD, META, "name", "Ljava/lang/String;");
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitFieldInsn(Opcodes.GETSTATIC, PLUGIN, "Version", "Ljava/lang/String;");
        mv.visitFieldInsn(Opcodes.PUTFIELD, META, "version", "Ljava/lang/String;");
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private LegacyJar read(String name, Map<String, byte[]> classes) throws IOException {
        Path p = dir.resolve(name);
        try (OutputStream os = Files.newOutputStream(p); ZipOutputStream zos = new ZipOutputStream(os)) {
            for (var e : classes.entrySet()) {
                zos.putNextEntry(new ZipEntry(e.getKey() + ".class"));
                zos.write(e.getValue());
                zos.closeEntry();
            }
        }
        LegacyJar jar = new LegacyJar(p);
        jar.version = LegacyVersion.V1_7_10;
        jar.coreModClass = PLUGIN.replace('/', '.');
        try (ZipFile zip = new ZipFile(p.toFile())) {
            CoreModContainers.read(zip, jar);
        }
        return jar;
    }

    @Test
    void aConstantContainerWithAConstantIdIsListedAsTheMod() throws IOException {
        LegacyJar jar = read("core.jar", Map.of(PLUGIN, plugin(CONTAINER.replace('/', '.')), CONTAINER, container("cpw/mods/fml/common/DummyModContainer", "TestCore")));
        assertNotNull(jar.containerMod);
        assertEquals("TestCore", jar.containerMod.legacyId);
        assertEquals("Test Core", jar.containerMod.name);
        assertEquals("0.0.0-legacy", jar.containerMod.version, "a version that is no constant falls back");
        assertEquals(CONTAINER, jar.containerMod.mainClass);
        assertTrue(jar.containerMod.containerOnly);
        assertTrue(jar.containerModIds.contains("TestCore"), "the id counts as installed for dependencies");
        assertFalse(jar.hasMods(), "no @Mod: no legacy lifecycle");
        assertEquals(List.of(jar.containerMod), jar.listedMods());
    }

    @Test
    void theVersionIsReadFromTheStaticFieldThePluginSetsFromAConstant() throws IOException {
        ClassNode plugin = new ClassNode();
        new ClassReader(plugin(CONTAINER.replace('/', '.'))).accept(plugin, 0);
        plugin.visitField(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "Version", "Ljava/lang/String;", null, null).visitEnd();
        MethodVisitor clinit = plugin.visitMethod(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
        clinit.visitCode();
        clinit.visitLdcInsn("1.4");
        clinit.visitFieldInsn(Opcodes.PUTSTATIC, PLUGIN, "Version", "Ljava/lang/String;");
        clinit.visitInsn(Opcodes.RETURN);
        clinit.visitMaxs(0, 0);
        clinit.visitEnd();
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        plugin.accept(cw);
        LegacyJar jar = read("v.jar", Map.of(PLUGIN, cw.toByteArray(), CONTAINER, container("cpw/mods/fml/common/DummyModContainer", "TestCore")));
        assertEquals("1.4", jar.containerMod.version);

        // a field the initializer sets twice is no constant
        ClassNode twice = new ClassNode();
        new ClassReader(cw.toByteArray()).accept(twice, 0);
        var insns = twice.methods.stream().filter(m -> m.name.equals("<clinit>")).findFirst().orElseThrow().instructions;
        insns.insertBefore(insns.getLast(), new org.objectweb.asm.tree.LdcInsnNode("2.0"));
        insns.insertBefore(insns.getLast(), new org.objectweb.asm.tree.FieldInsnNode(Opcodes.PUTSTATIC, PLUGIN, "Version", "Ljava/lang/String;"));
        ClassWriter cw2 = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        twice.accept(cw2);
        assertNull(CoreModContainers.staticConstant(cw2.toByteArray(), "Version"));
    }

    @Test
    void anythingElseStaysALibrary() throws IOException {
        // the plugin does not name its container by a constant
        assertNull(read("a.jar", Map.of(PLUGIN, plugin(null), CONTAINER, container("cpw/mods/fml/common/DummyModContainer", "TestCore"))).containerMod);
        // the container does not extend DummyModContainer
        assertNull(read("b.jar", Map.of(PLUGIN, plugin(CONTAINER.replace('/', '.')), CONTAINER, container("java/lang/Object", "TestCore"))).containerMod);
        // no constant id
        assertNull(read("c.jar", Map.of(PLUGIN, plugin(CONTAINER.replace('/', '.')), CONTAINER, container("cpw/mods/fml/common/DummyModContainer", null))).containerMod);
        // the named class is not in the jar
        assertNull(read("d.jar", Map.of(PLUGIN, plugin("test.core.Missing"))).containerMod);
    }

    @Test
    void aRealModOfTheSameIdWins() throws IOException {
        LegacyJar core = read("core.jar", Map.of(PLUGIN, plugin(CONTAINER.replace('/', '.')), CONTAINER, container("cpw/mods/fml/common/DummyModContainer", "TestCore")));
        LegacyJar real = new LegacyJar(dir.resolve("real.jar"));
        LegacyModDecl decl = new LegacyModDecl();
        decl.legacyId = "testcore";
        decl.mainClass = "test/Real";
        real.mods.add(decl);
        assertEquals(List.of("core.jar"), CoreModContainers.resolve(List.of(core, real), Set.of()));
        assertNull(core.containerMod);

        LegacyJar again = read("core2.jar", Map.of(PLUGIN, plugin(CONTAINER.replace('/', '.')), CONTAINER, container("cpw/mods/fml/common/DummyModContainer", "TestCore")));
        assertEquals(List.of("core2.jar"), CoreModContainers.resolve(List.of(again), Set.of("testcore")), "a modern mod of the pack wins too");
        LegacyJar alone = read("core3.jar", Map.of(PLUGIN, plugin(CONTAINER.replace('/', '.')), CONTAINER, container("cpw/mods/fml/common/DummyModContainer", "TestCore")));
        assertEquals(List.of(), CoreModContainers.resolve(List.of(alone), Set.of()));
        assertNotNull(alone.containerMod);
    }

    @Test
    void theJarIsAModFileWithAnEntrypointThatDoesNothing() throws IOException {
        LegacyJar jar = read("core.jar", Map.of(PLUGIN, plugin(CONTAINER.replace('/', '.')), CONTAINER, container("cpw/mods/fml/common/DummyModContainer", "TestCore")));
        jar.mixinConfigResources.add("mcc_coremod/additions.mixins.json");
        String toml = new String(ModMetadataGenerator.modsToml(jar), StandardCharsets.UTF_8);
        assertTrue(toml.contains("[[mods]]\nmodId=\"testcore\""), toml);
        assertTrue(toml.contains("[[mixins]]\nconfig=\"mcc_coremod/additions.mixins.json\""), toml);
        ClassNode entry = new ClassNode();
        new ClassReader(ModMetadataGenerator.entrypointClass(jar, jar.containerMod)).accept(entry, 0);
        assertEquals(ModMetadataGenerator.entrypointName(jar.containerMod), entry.name);
        assertEquals(1, entry.methods.size());
        assertEquals("()V", entry.methods.get(0).desc, "no mod bus or container: the plugin's container runs itself");
        assertTrue(entry.methods.get(0).instructions.size() <= 4, "the constructor only calls Object.<init>");
    }
}
