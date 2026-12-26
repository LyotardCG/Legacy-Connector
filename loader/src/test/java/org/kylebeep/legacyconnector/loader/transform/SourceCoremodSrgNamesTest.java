package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.EmbeddedJar;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/**
 * Coremods of 1.8.9 to 1.11.2 jars that name their targets by SRG id are told they run obfuscated and are shown 1.12.2's classes in SRG names only; those
 * that write their own version's obfuscated names stay as they were (issue 704). The coremods here are made up; the vanilla jar is one class with the
 * obfuscated names of 1.12.2's ModelBiped ({@code bpx}).
 */
class SourceCoremodSrgNamesTest {
    /** Never cleaned here: the coremod class loader keeps its jars open, which Windows does not delete. */
    @TempDir(cleanup = CleanupMode.NEVER)
    static Path temp;
    private static Path vanilla;
    private static Path vanilla1710;

    private static final String PLUGIN = """
            package %1$s;
            public class Plugin implements %2$s.fml.relauncher.IFMLLoadingPlugin {
                public static boolean obf;
                public String[] getASMTransformerClass() { return new String[] {"%1$s.Transformer"}; }
                public String getModContainerClass() { return null; }
                public String getSetupClass() { return null; }
                public void injectData(java.util.Map<String, Object> data) { obf = (Boolean) data.get("runtimeDeobfuscationEnabled"); }
                public String getAccessTransformerClass() { return null; }
            }
            """;

    /** %2$s: the test for a target method {@code m}; %3$s: what is done to it. */
    private static final String TRANSFORMER = """
            package %1$s;
            import org.objectweb.asm.*;
            import org.objectweb.asm.tree.*;
            public class Transformer implements net.minecraft.launchwrapper.IClassTransformer {
                public byte[] transform(String name, String transformedName, byte[] bytes) {
                    if (!transformedName.equals("net.minecraft.client.model.ModelBiped")) return bytes;
                    ClassNode c = new ClassNode();
                    new ClassReader(bytes).accept(c, 0);
                    for (MethodNode m : new java.util.ArrayList<>(c.methods)) {
                        if (!(%2$s)) continue;
                        %3$s
                    }
                    ClassWriter w = new ClassWriter(0);
                    c.accept(w);
                    return w.toByteArray();
                }
                static void hook(MethodNode m, String desc) {
                    InsnList l = new InsnList();
                    l.add(new InsnNode(Opcodes.ACONST_NULL));
                    l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "%1$s/Hooks", "pose", desc, false));
                    m.instructions.insert(l);
                    m.maxStack = 4;
                }
            }
            """;

    @BeforeAll
    static void vanillaClasses() throws Exception {
        // setRotationAngles, and a method whose obfuscated name is that of another method in the coremod's own version
        vanilla = client("bpx", "a", "(FFFFFFLvg;)V", "a", "(Z)V");
        vanilla1710 = client("bhm", "a", "(FFFFFFLsa;)V", "b", "(F)V");
    }

    /** A client jar with one class. */
    private static Path client(String name, String... methods) throws Exception {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        for (int i = 0; i < methods.length; i += 2) {
            var mv = w.visitMethod(Opcodes.ACC_PUBLIC, methods[i], methods[i + 1], null, null);
            mv.visitCode();
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(0, 8);
            mv.visitEnd();
        }
        w.visitEnd();
        Path jar = temp.resolve(name + "-client.jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new JarEntry(name + ".class"));
            out.write(w.toByteArray());
        }
        return jar;
    }

    private static LegacyJar coremod(String pkg, String test, String action, LegacyVersion source) throws Exception {
        LegacyVersion host = source == LegacyVersion.V1_7_2 ? LegacyVersion.V1_7_10 : LegacyVersion.V1_12_2;
        Path api = temp.resolve("api-" + host.id() + ".jar");
        if (!Files.exists(api)) EmbeddedJar.find("/META-INF/legacyconnector/coremod-api/" + host.id()).extract(api);
        Path src = Files.createDirectories(temp.resolve("src-" + pkg));
        Path classes = Files.createDirectories(temp.resolve("classes-" + pkg));
        Path plugin = Files.writeString(src.resolve("Plugin.java"), PLUGIN.formatted(pkg, host == LegacyVersion.V1_7_10 ? "cpw.mods" : "net.minecraftforge"));
        Path transformer = Files.writeString(src.resolve("Transformer.java"), TRANSFORMER.formatted(pkg, test, action));
        var compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler);
        assertEquals(0, compiler.run(null, null, null, "-proc:none", "-nowarn", "-cp", api + File.pathSeparator + System.getProperty("java.class.path"),
                "-d", classes.toString(), plugin.toString(), transformer.toString()));
        Path jar = temp.resolve(pkg + ".jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar))) {
            for (String n : List.of("Plugin", "Transformer")) {
                out.putNextEntry(new JarEntry(pkg + "/" + n + ".class"));
                out.write(Files.readAllBytes(classes.resolve(pkg).resolve(n + ".class")));
            }
        }
        LegacyJar j = new LegacyJar(jar);
        j.version = host;
        j.sourceVersion = source;
        j.coreModClass = pkg + ".Plugin";
        return j;
    }

    private static LegacyCoreModTransformers load(LegacyJar jar) throws Exception {
        Path cache = Files.createTempDirectory(temp, "cache-");
        LegacyCoreModTransformers t = LegacyCoreModTransformers.load(List.of(jar), cache, temp, "SERVER", null, jar.version);
        assertFalse(t.isEmpty());
        return t;
    }

    private static List<String> hooks(LegacyJar jar) throws Exception {
        List<String> out = new ArrayList<>();
        for (var h : CoremodHookScan.hooks(CoremodHookScan.changes(load(jar), jar.version == LegacyVersion.V1_7_10 ? vanilla1710 : vanilla, jar.version.id()))) out.add(h.toString());
        return out;
    }

    private static final String BY_ID = "m.name.equals(Plugin.obf ? \"func_78087_a\" : \"setRotationAngles\") || m.name.equals(\"a\") && m.desc.equals(\"(Z)V\")";

    @Test
    void srgIdCoremodPatches1122sMethod() throws Exception {
        LegacyJar jar = coremod("byid", BY_ID, "hook(m, \"(Lnet/minecraft/client/renderer/VertexBuffer;)V\");", LegacyVersion.V1_10_2);
        assertTrue(SourceCoremodNames.bySrgId(jar));
        assertTrue(LegacyCoreModTransformers.obfuscatedNames(jar, SourceCoremodNames.kind(jar)));
        List<String> hooks = hooks(jar);
        // once, at the method with the id; not at 1.12.2's own a(Z)V, and with the class name 1.12.2 has
        assertEquals(1, hooks.size(), hooks.toString());
        assertTrue(hooks.get(0).startsWith("net/minecraft/client/model/ModelBiped.func_78087_a(FFFFFFLnet/minecraft/entity/Entity;)V"), hooks.get(0));
        assertTrue(hooks.get(0).endsWith("byid/Hooks.pose(Lnet/minecraft/client/renderer/BufferBuilder;)V"), hooks.get(0));
        assertEquals(Map.of("byid.Transformer", "1.10.2"), load(jar).srgSources("1.12.2"));
    }

    @Test
    void notchWriterIsToldMcpNames() throws Exception {
        LegacyJar jar = coremod("writer", "m.name.equals(\"a\") || m.desc.startsWith(\"(FFFFFF\")",
                "c.fields.add(new FieldNode(1, \"told\", Plugin.obf ? \"Lbuh;\" : \"Lnet/minecraft/client/renderer/entity/RenderPlayer;\", null, null)); break;", LegacyVersion.V1_9_4);
        assertFalse(SourceCoremodNames.bySrgId(jar));
        var changes = CoremodHookScan.changes(load(jar), vanilla, "1.12.2");
        assertEquals(1, changes.size());
        assertTrue(changes.get(0).obfuscated(), "still shown the obfuscated class first");
        assertEquals("Lnet/minecraft/client/renderer/entity/RenderPlayer;", changes.get(0).after().fields.get(0).desc);
    }

    private static final String BY_NOTCH_OR_MCP = "m.name.equals(Plugin.obf ? \"a\" : \"setRotationAngles\") && m.desc.equals(Plugin.obf ? \"(FFFFFFLrr;)V\" : \"(FFFFFFLnet/minecraft/entity/Entity;)V\")";

    /** A coremod told that it runs in a development environment finds the names it had there. */
    @Test
    void notchCoremodFindsItsMcpNames() throws Exception {
        LegacyJar jar = coremod("bymcp", BY_NOTCH_OR_MCP, "hook(m, \"(Lnet/minecraft/client/renderer/VertexBuffer;)V\");", LegacyVersion.V1_9_4);
        assertFalse(SourceCoremodNames.bySrgId(jar));
        List<String> hooks = hooks(jar);
        assertEquals(1, hooks.size(), hooks.toString());
        assertTrue(hooks.get(0).startsWith("net/minecraft/client/model/ModelBiped.func_78087_a(FFFFFFLnet/minecraft/entity/Entity;)V"), hooks.get(0));
        assertTrue(hooks.get(0).endsWith("bymcp/Hooks.pose(Lnet/minecraft/client/renderer/BufferBuilder;)V"), hooks.get(0));
        assertEquals(Map.of("bymcp.Transformer", "1.9.4"), load(jar).mcpSources("1.12.2"));
    }

    /** One that renames what it patches (Render Player API) keeps only what it adds. */
    @Test
    void renamedMethodsAreNotTaken() throws Exception {
        LegacyJar jar = coremod("wraps", BY_NOTCH_OR_MCP, "m.name = \"localSetRotationAngles\";", LegacyVersion.V1_9_4);
        assertEquals(List.of(), CoremodHookScan.changes(load(jar), vanilla, "1.12.2"));
    }

    @Test
    void patchWithOwnNotchNamesIsLeftOut() throws Exception {
        LegacyJar jar = coremod("mixed", BY_ID, "hook(m, Plugin.obf ? \"(Lbuh;)V\" : \"(Ljava/lang/Object;)V\");", LegacyVersion.V1_9_4);
        assertTrue(SourceCoremodNames.bySrgId(jar));
        assertEquals(List.of(), hooks(jar));
    }

    @Test
    void nativeCoremodSeesBothForms() throws Exception {
        LegacyJar jar = coremod("plain", BY_ID, "hook(m, \"(Ljava/lang/Object;)V\");", null);
        assertFalse(SourceCoremodNames.bySrgId(jar));
        List<String> hooks = hooks(jar);
        assertEquals(1, hooks.size(), hooks.toString());
        assertFalse(hooks.get(0).contains("func_78087_a"), hooks.get(0));
        assertTrue(load(jar).srgSources("1.12.2").isEmpty());
    }

    private static final String UNMAP = "%s.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper.INSTANCE.unmap(\"net/minecraft/world/World\")";

    /** Names from FML's remapper are the hosting version's and are read back, in Minecraft's classes and in a mod's. */
    @Test
    void namesFromTheRemapperAreKept() throws Exception {
        for (LegacyVersion v : new LegacyVersion[] {LegacyVersion.V1_10_2, LegacyVersion.V1_7_2}) {
            LegacyJar jar = coremod("unmap" + v.ordinal(), BY_ID, "hook(m, \"(L\" + " + UNMAP.formatted(v == LegacyVersion.V1_7_2 ? "cpw.mods" : "net.minecraftforge") + " + \";)V\");", v);
            List<String> hooks = hooks(jar);
            assertEquals(1, hooks.size(), hooks.toString());
            assertTrue(hooks.get(0).endsWith("Hooks.pose(Lnet/minecraft/world/World;)V"), hooks.get(0));
            // the transformer only looks at the class name: the same class as a mod's
            ClassWriter w = new ClassWriter(0);
            w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "net/minecraft/client/model/ModelBiped", null, "java/lang/Object", null);
            var mv = w.visitMethod(Opcodes.ACC_PUBLIC, "func_78087_a", "()V", null, null);
            mv.visitCode();
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(0, 1);
            mv.visitEnd();
            w.visitEnd();
            byte[] out = load(jar).apply("net/minecraft/client/model/ModelBiped", w.toByteArray());
            assertTrue(new String(out, java.nio.charset.StandardCharsets.ISO_8859_1).contains("(Lnet/minecraft/world/World;)V"), v.id());
        }
    }

    @Test
    void a172CoremodBySrgIdSeesNoNotchNames() throws Exception {
        String test = "m.name.equals(Plugin.obf ? \"func_78087_a\" : \"setRotationAngles\") || m.name.equals(\"b\") && m.desc.equals(\"(F)V\")";
        List<String> hooks = hooks(coremod("byid172", test, "hook(m, \"(Ljava/lang/Object;)V\");", LegacyVersion.V1_7_2));
        assertEquals(1, hooks.size(), hooks.toString());
        assertTrue(hooks.get(0).contains("ModelBiped.func_78087_a("), hooks.get(0));
    }

    @Test
    void a172NotchWriterIsToldMcpNames() throws Exception {
        LegacyJar jar = coremod("writer172", "m.name.equals(\"a\")",
                "c.fields.add(new FieldNode(1, \"told\", Plugin.obf ? \"Lbnn;\" : \"Lnet/minecraft/client/renderer/entity/RenderPlayer;\", null, null)); break;", LegacyVersion.V1_7_2);
        assertEquals(SourceCoremodNames.Kind.NOTCH, SourceCoremodNames.kind(jar));
        var changes = CoremodHookScan.changes(load(jar), vanilla1710, "1.7.10");
        assertEquals(1, changes.size());
        assertEquals("Lnet/minecraft/client/renderer/entity/RenderPlayer;", changes.get(0).after().fields.get(0).desc);
        assertEquals(1, SourceCoremodNotes.apply(List.of(jar)).size());
    }

    @Test
    void criterion() {
        // a target known by three names; ids in a list; only obfuscated names; mostly obfuscated names
        assertEquals(SourceCoremodNames.Kind.SRG_ID, SourceCoremodNames.kind(List.of("setRotationAngles", "func_78087_a", "a", "(FFFFFFLnet/minecraft/entity/Entity;)V", "(FFFFFFLrw;)V")));
        assertEquals(SourceCoremodNames.Kind.SRG_ID, SourceCoremodNames.kind(List.of("(Ljava/util/List;)V", "func_175708_f,func_175670_e")));
        assertEquals(SourceCoremodNames.Kind.NOTCH, SourceCoremodNames.kind(List.of("buh", "(Lbtv;)Z", "field_147037_w")));
        assertEquals(SourceCoremodNames.Kind.NOTCH, SourceCoremodNames.kind(List.of("func_180548_c", "(Lbnk;)V", "(Lbln;Ljava/lang/String;)V", "(Lgl;)V")));
        assertEquals(SourceCoremodNames.Kind.OTHER, SourceCoremodNames.kind(List.of("setRotationAngles", "(Ljava/util/List;)V")));
    }

    @Test
    void notesSayWhichIsWhich() throws Exception {
        LegacyJar byId = coremod("noted", BY_ID, "hook(m, \"(Ljava/lang/Object;)V\");", LegacyVersion.V1_11_2);
        List<String> log = SourceCoremodNotes.apply(List.of(byId));
        assertTrue(log.get(0).contains("replayed"), log.get(0));
        assertTrue(byId.notes.get(0).contains("replayed"), byId.notes.get(0));
    }
}
