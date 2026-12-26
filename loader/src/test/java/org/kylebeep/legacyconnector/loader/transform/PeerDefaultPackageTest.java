package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.McpMappings;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/**
 * Classes without a package in another jar, seen from a 1.4.7 mod that extends or names them (Tropicraft over CoroAI's {@code c_EnhAI}). In 1.4.7's names {@code lq} is Entity,
 * {@code md} EntityLiving and {@code mi} EntityCreature; {@code x()V} is Entity's setDead.
 */
class PeerDefaultPackageTest {
    @TempDir Path temp;

    private static byte[] type(String name, String superName, String source, String... calls) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, name, null, superName, null);
        w.visitSource(source, null);
        if (calls.length > 0) {
            MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "useAll", "()V", null, null);
            m.visitCode();
            for (String call : calls) {
                m.visitInsn(Opcodes.ACONST_NULL);
                m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, call, "x", "()V", false);
            }
            m.visitInsn(Opcodes.RETURN);
            m.visitMaxs(0, 0);
            m.visitEnd();
        }
        w.visitEnd();
        return w.toByteArray();
    }

    private LegacyJar jar(String file, Map<String, byte[]> classes) throws Exception {
        Path path = temp.resolve(file);
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(path))) {
            for (var e : classes.entrySet()) {
                out.putNextEntry(new JarEntry(e.getKey() + ".class"));
                out.write(e.getValue());
                out.closeEntry();
            }
        }
        LegacyJar jar = new LegacyJar(path);
        jar.version = LegacyVersion.V1_4_7;
        return jar;
    }

    /** {@code [superclass, owner.name of each call]} of the class {@code mod/Mine} translated beside {@code library}. */
    private List<String> translate(Map<String, byte[]> library, byte[] mine) throws Exception {
        LegacyJarTransformer transformer = new LegacyJarTransformer(new ShimIndex(Map.of()), getClass().getClassLoader());
        PeerClasses peers = new PeerClasses();
        peers.add(transformer.scan(jar("library.jar", library)));
        Path output = temp.resolve("translated.jar");
        transformer.transform(jar("mine.jar", Map.of("mod/Mine", mine)), output, peers.classes());
        try (ZipFile zip = new ZipFile(output.toFile())) {
            ClassNode node = new ClassNode();
            new ClassReader(zip.getInputStream(zip.getEntry("mod/Mine.class"))).accept(node, 0);
            List<String> out = new ArrayList<>(List.of(node.superName));
            for (var m : node.methods) if (m.name.equals("useAll")) for (var i : m.instructions) if (i instanceof MethodInsnNode c) out.add(c.owner + "." + c.name);
            return out;
        }
    }

    private static String member(String call) {
        return call.substring(call.lastIndexOf('.') + 1);
    }

    @Test
    void aMemberInheritedThroughAnotherModsClassWithoutAPackageIsRenamed() throws Exception {
        List<String> r = translate(Map.of("c_Base", type("c_Base", "lq", "c_Base.java")), type("mod/Mine", "c_Base", "Mine.java", "lq", "mod/Mine", "c_Base"));
        assertEquals("setDead", member(r.get(1)), "Entity's own");
        assertEquals("setDead", member(r.get(2)), "through the mod's class, whose superclass is in the other jar");
        assertEquals("setDead", member(r.get(3)), "on the other jar's class");
    }

    /** A jar mod: the copy of EntityLiving under its short name does not become the other jar's class. */
    @Test
    void aVanillaClassUnderItsShortNameInAnotherJarStaysTheGames() throws Exception {
        List<String> r = translate(Map.of("md", type("md", "java/lang/Object", "EntityLiving.java")), type("mod/Mine", "md", "Mine.java", "md", "mod/Mine"));
        assertTrue(r.get(0).contains("net/minecraft/entity/"), r.toString());
        assertEquals("setDead", member(r.get(1)));
        assertEquals("setDead", member(r.get(2)));
    }

    /** A mod's own class that happens to have a game class's short name (its source file says so): another jar that uses the name means the game's class, as its class loader gave it. */
    @Test
    void aModClassWithAGameClassesShortNameIsNotTakenForAnotherJar() throws Exception {
        List<String> r = translate(Map.of("mi", type("mi", "java/lang/Object", "Goblin.java")), type("mod/Mine", "mi", "Mine.java", "mi", "mod/Mine"));
        assertTrue(r.get(0).endsWith("net/minecraft/entity/EntityCreature"), r.toString());
        assertEquals("setDead", member(r.get(1)));
        assertEquals("setDead", member(r.get(2)));
    }

    @Test
    void theVersionsOwnTableSaysWhatIsAGameClass() {
        LegacyRemapper r = new LegacyRemapper(LegacyVersion.V1_4_7, McpMappings.forVersion(LegacyVersion.V1_4_7), new ShimIndex(Map.of()), null);
        assertTrue(r.gameClass("mi"));
        assertTrue(r.gameClass("BaseMod"));
        assertFalse(r.gameClass("c_EnhAI"));
        assertFalse(r.gameClass("zzz"), "short, but no class of 1.4.7");
    }
}
