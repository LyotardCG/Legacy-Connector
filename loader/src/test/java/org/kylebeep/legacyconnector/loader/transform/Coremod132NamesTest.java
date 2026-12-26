package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.NotchNames;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A coremod of a 1.3.2 jar names game classes as 1.3.2 did: {@code agu} is BlockMobSpawner there and IntCache in 1.4.7, whose classes it is shown
 * ({@link Notch132View}). The table rows are a made-up part of the join table, over 1.4.7's own names: {@code ald} BlockMobSpawner, {@code ou} a class with a method.
 */
class Coremod132NamesTest {
    private static final String TABLE = String.join("\n",
            "C\tc\tagu\tald",
            "C\tc\tup\tyc",
            "M\tc\tagu\tb\t(Lup;)V\tald\ta\t(Lyc;)V",
            "F\tc\tagu\tq\tLup;\tald\tz\tLyc;");

    private static Notch132View view() throws Exception {
        return new Notch132View(Notch125To147.parse(new BufferedReader(new StringReader(TABLE)))[0], NotchNames.get("1.4.7"));
    }

    private static byte[] spawner147() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "ald", null, "java/lang/Object", null);
        w.visitField(Opcodes.ACC_PUBLIC, "z", "Lyc;", null, null).visitEnd();
        var mv = w.visitMethod(Opcodes.ACC_PUBLIC, "a", "(Lyc;)V", null, null);
        mv.visitCode();
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        mv.visitFieldInsn(Opcodes.PUTFIELD, "ald", "z", "Lyc;");
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(2, 2);
        mv.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static ClassNode node(byte[] b) {
        ClassNode n = new ClassNode();
        new ClassReader(b).accept(n, 0);
        return n;
    }

    @Test
    void theClassIsShownInTheCoremodsNamesAndItsPatchComesBack() throws Exception {
        Notch132View view = view();
        ClassNode shown = node(view.shown(spawner147()));
        assertEquals("agu", shown.name);
        assertEquals("q", shown.fields.get(0).name);
        assertEquals("b(Lup;)V", shown.methods.get(0).name + shown.methods.get(0).desc);
        // what a 1.3.2 transformer does: a hook call, and a call of the game by 1.3.2's name
        MethodNode m = shown.methods.get(0);
        m.instructions.insert(new MethodInsnNode(Opcodes.INVOKESTATIC, "mod/Hooks", "placed", "(Lup;)V", false));
        m.instructions.insert(new InsnNode(Opcodes.ACONST_NULL));
        MethodNode added = new MethodNode(Opcodes.ACC_PUBLIC, "helper", "(Lagu;)V", null, null);
        added.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "agu", "b", "(Lup;)V", false));
        added.instructions.add(new InsnNode(Opcodes.RETURN));
        shown.methods.add(added);
        ClassWriter w = new ClassWriter(0);
        shown.accept(w);
        ClassNode back = node(view.back(w.toByteArray()));
        assertEquals("ald", back.name);
        assertEquals("a(Lyc;)V", back.methods.get(0).name + back.methods.get(0).desc);
        assertEquals("(Lyc;)V", ((MethodInsnNode) back.methods.get(0).instructions.get(1)).desc);
        assertEquals("helper(Lald;)V", back.methods.get(1).name + back.methods.get(1).desc);
        MethodInsnNode call = (MethodInsnNode) back.methods.get(1).instructions.get(0);
        assertEquals("ald.a(Lyc;)V", call.owner + "." + call.name + call.desc);
    }

    private static byte[] block(String superName, String method, String desc, String owner, String own) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "mod/Cage", null, superName, null);
        for (String name : new String[] {method, own}) {
            var mv = w.visitMethod(Opcodes.ACC_PUBLIC, name, desc, null, null);
            mv.visitCode();
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitMethodInsn(Opcodes.INVOKESPECIAL, owner, method, desc, false);
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(2, 2);
            mv.visitEnd();
        }
        w.visitEnd();
        return w.toByteArray();
    }

    private static Notch132View view(boolean cage132, String superName) throws Exception {
        return new Notch132View(Notch125To147.parse(new BufferedReader(new StringReader(TABLE)))[0], NotchNames.get("1.4.7"),
                c -> c.equals("mod/Cage") ? new Notch132View.ModClass(new String[] {superName}, cage132) : null);
    }

    /** A set with mods of both versions: an override in a 1.4.7 mod's class has 1.3.2's name for a 1.3.2 coremod. */
    @Test
    void aModClassOf147IsShownToA132Coremod() throws Exception {
        Notch132View view = view(false, "ald");
        byte[] cage = block("ald", "a", "(Lyc;)V", "ald", "tick");
        ClassNode shown = node(view.shown(cage));
        assertEquals("agu", shown.superName);
        assertEquals("b(Lup;)V", shown.methods.get(0).name + shown.methods.get(0).desc);
        assertEquals("tick(Lup;)V", shown.methods.get(1).name + shown.methods.get(1).desc);
        assertFalse(LegacyCoreModTransformers.changedStructure(cage, view.back(view.shown(cage))));
    }

    @Test
    void aModClassOf132IsShownToA147Coremod() throws Exception {
        Notch132View view = view(true, "agu");
        byte[] cage = block("agu", "b", "(Lup;)V", "agu", "c"); // c: no name the table has
        assertEquals(null, view.throughHostNames(cage, b -> b), "nothing changed");
        ClassNode[] seen = new ClassNode[1];
        ClassNode home = node(view.throughHostNames(cage, b -> {
            seen[0] = node(b);
            ClassNode n = node(b);
            n.methods.get(0).instructions.insert(new MethodInsnNode(Opcodes.INVOKESTATIC, "other/Hooks", "placed", "(Lyc;)V", false));
            n.methods.get(0).instructions.insert(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
            ClassWriter w = new ClassWriter(0);
            n.accept(w);
            return w.toByteArray();
        }));
        assertEquals("ald", seen[0].superName);
        assertEquals("a(Lyc;)V", seen[0].methods.get(0).name + seen[0].methods.get(0).desc);
        assertEquals("mcc132$c", seen[0].methods.get(1).name);
        assertEquals("agu", home.superName);
        assertEquals("b(Lup;)V", home.methods.get(0).name + home.methods.get(0).desc);
        assertEquals("(Lup;)V", ((MethodInsnNode) home.methods.get(0).instructions.get(1)).desc);
        assertEquals("c", home.methods.get(1).name);
    }

    /** 1.4.7's own {@code agu} (IntCache) must not be taken for 1.3.2's. */
    @Test
    void aClassWithoutCounterpartHasANameNoCoremodAsksFor() throws Exception {
        Notch132View view = view();
        assertEquals("mcc147$agu", view.toSource.map("agu"));
        assertEquals("agu", view.toHost.map("mcc147$agu"));
        assertEquals("net/minecraft/client/Minecraft", view.toSource.map("net/minecraft/client/Minecraft"));
        assertEquals("java/lang/String", view.toSource.map("java/lang/String"));
    }

    @Test
    void anUntouchedClassComesBackAsItWas() throws Exception {
        assertFalse(LegacyCoreModTransformers.changedStructure(spawner147(), view().back(view().shown(spawner147()))));
        assertTrue(LegacyCoreModTransformers.changedStructure(spawner147(), view().shown(spawner147())));
    }

    private static final String SOURCE = """
            package cm132;
            import org.objectweb.asm.*;
            import org.objectweb.asm.tree.*;
            public class %s implements cpw.mods.fml.relauncher.%s {
            %s
            }
            """;

    /** Through the loader and the scan, with a made-up 1.3.2 plugin; needs the real join table ({@code -Pmappings125}), skipped without it. */
    @Test
    void aTransformerOfA132JarPatchesTheClassItMeans() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeTrue(Notch125To147.table132() != null, "built without -Pmappings125");
        Path temp = Files.createTempDirectory("lc-coremod132-"); // not a TempDir: the coremod class loader keeps its jars open
        Path api = temp.resolve("api.jar");
        org.kylebeep.legacyconnector.loader.EmbeddedJar.find("/META-INF/legacyconnector/coremod-api/1.6.4").extract(api);
        Path plugin = Files.writeString(temp.resolve("Plugin.java"), SOURCE.formatted("Plugin", "IFMLLoadingPlugin", """
                public String[] getLibraryRequestClass() { return null; }
                public String[] getASMTransformerClass() { return new String[] {"cm132.Transformer"}; }
                public String getModContainerClass() { return null; }
                public String getSetupClass() { return null; }
                public void injectData(java.util.Map<String, Object> data) {}
                """));
        Path transformer = Files.writeString(temp.resolve("Transformer.java"), SOURCE.formatted("Transformer", "IClassTransformer", """
                public byte[] transform(String name, byte[] bytes) {
                    if (!name.equals("agu")) return bytes;
                    ClassNode c = new ClassNode();
                    new ClassReader(bytes).accept(c, 0);
                    for (MethodNode m : c.methods) m.instructions.insert(new MethodInsnNode(Opcodes.INVOKESTATIC, "cm132/Hooks", "spawner", "()V", false));
                    ClassWriter w = new ClassWriter(0);
                    c.accept(w);
                    return w.toByteArray();
                }
                """));
        assertEquals(0, javax.tools.ToolProvider.getSystemJavaCompiler().run(null, null, null, "-proc:none", "-nowarn", "-cp",
                api + java.io.File.pathSeparator + System.getProperty("java.class.path"), "-d", temp.toString(), plugin.toString(), transformer.toString()));
        Path jar = zip(temp.resolve("mod.jar"), "cm132/Plugin", Files.readAllBytes(temp.resolve("cm132/Plugin.class")), "cm132/Transformer", Files.readAllBytes(temp.resolve("cm132/Transformer.class")));
        // 1.4.7's BlockMobSpawner, and the class that has its 1.3.2 name in 1.4.7
        ClassWriter other = new ClassWriter(0);
        other.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "agu", null, "java/lang/Object", null);
        var mv = other.visitMethod(Opcodes.ACC_PUBLIC, "a", "()V", null, null);
        mv.visitCode();
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 1);
        mv.visitEnd();
        other.visitEnd();
        Path client = zip(temp.resolve("client.jar"), "ald", spawner147(), "agu", other.toByteArray());

        var j = new org.kylebeep.legacyconnector.loader.LegacyJar(jar);
        j.version = LegacyVersion.V1_4_7;
        j.coreModClass = "cm132.Plugin";
        for (LegacyVersion source : new LegacyVersion[] {LegacyVersion.V1_3_2, null}) {
            j.sourceVersion = source;
            var set = LegacyCoreModTransformers.load(java.util.List.of(j), Files.createTempDirectory(temp, "cache"), temp, "CLIENT", null, LegacyVersion.V1_6_4);
            assertFalse(set.isEmpty());
            var changes = CoremodHookScan.changes(set, client, "1.4.7");
            assertEquals(1, changes.size());
            String patched = NotchNames.get("1.4.7").mcpClass(source == null ? "agu" : "ald"); // a 1.4.7 jar means 1.4.7's
            assertEquals(patched, changes.get(0).className());
            assertEquals(patched, changes.get(0).after().name);
        }
    }

    private static Path zip(Path file, Object... entries) throws Exception {
        try (var out = new java.util.jar.JarOutputStream(Files.newOutputStream(file))) {
            for (int i = 0; i < entries.length; i += 2) {
                out.putNextEntry(new java.util.jar.JarEntry(entries[i] + ".class"));
                out.write((byte[]) entries[i + 1]);
            }
        }
        return file;
    }
}
