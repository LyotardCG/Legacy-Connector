package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.InputStream;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;

/**
 * Mods build and load their config specs early, some in mixin config plugins, before the mixin configs are prepared: a Minecraft class loaded there
 * makes every mixin targeting it fail "loaded too early" (the ATM7 1.18.2 pack stopped at startup with {@code SignalGetterHookMixin} when
 * {@code ForgeConfigSpec.setConfig} went to {@code ForgeApi1201}, whose verification loads {@code LevelAccessor}). {@link ConfigSpecs1201} names no
 * Minecraft class (config classes of FML and NeoForge are loaded by the mod's own spec code already), and the layer classes it calls initialize
 * without one.
 */
class ConfigSpecs1201NoMinecraftClassesTest {
    @Test
    void theConfigSpecHelpersNameNoMinecraftClassAndTheLayerClassesTheyCallInitializeWithoutOne() throws Exception {
        // ConfigSpecs1201 is loaded and verified at the first call: its constant pool names no Minecraft class. The layer classes it calls are loaded
        // and initialized when a helper runs (specSetConfig asks FMLJavaModLoadingContext for the active container, ReflectionCompat opens FML's
        // LoadedConfig): their static init touches no Minecraft class; what their other methods name resolves only when those run.
        String root = "legacyconnector/v1_20_1/ConfigSpecs1201";
        Set<String> problems = new TreeSet<>();
        Set<String> called = new LinkedHashSet<>();
        for (String named : classesNamedBy(root)) {
            if (named.startsWith("net/minecraft/")) problems.add(root + " names " + named);
            else if (named.startsWith("org/kylepitcock/") || named.startsWith("legacyconnector/")) called.add(named);
        }
        for (String name : called) {
            for (String named : staticInitNames(name)) {
                if (named.startsWith("net/minecraft/")) problems.add(name + " (static init) names " + named);
            }
        }
        assertEquals(Set.of(), problems, "called: " + called);
    }

    @Test
    void everyRewriteOfAConfigSpecMethodGoesToAHelperThatNamesNoMinecraftClass() throws Exception {
        Set<String> problems = new TreeSet<>();
        int rows = 0;
        for (var stage : org.kylepitcock.legacyconnector.loader.transform.ForwardStage.ALL) {
            try (InputStream in = ConfigSpecs1201NoMinecraftClassesTest.class.getResourceAsStream("/legacyconnector/forward/" + stage.dir() + "/forge-call-rewrites.tsv")) {
                if (in == null) continue;
                for (String line : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\r?\n")) {
                    if (line.isBlank() || line.startsWith("#")) continue;
                    String[] f = line.split("\t");
                    if (f.length < 2 || !(f[0].startsWith("net/neoforged/neoforge/common/ModConfigSpec") || f[0].startsWith("net/neoforged/fml/config/"))) continue;
                    String helper = f[1];
                    String owner = helper.startsWith("Early.") ? "legacyconnector/v1_20_1/Early1201"
                            : helper.indexOf('/') >= 0 ? (helper.lastIndexOf('.') > helper.lastIndexOf('/') ? helper.substring(0, helper.lastIndexOf('.')) : helper)
                            : "legacyconnector/v1_20_1/ForgeApi1201";
                    rows++;
                    for (String named : classesNamedBy(owner)) {
                        if (named.startsWith("net/minecraft/")) {
                            problems.add(stage.dir() + " " + f[0] + " -> " + owner + " (names " + named + ")");
                            break;
                        }
                    }
                }
            }
        }
        org.junit.jupiter.api.Assertions.assertTrue(rows > 0);
        assertEquals(Set.of(), problems);
    }

    /** The classes the static initializer of a class names (owners, types, class constants). */
    private static Set<String> staticInitNames(String internalName) throws Exception {
        org.objectweb.asm.tree.ClassNode node = new org.objectweb.asm.tree.ClassNode();
        try (InputStream in = ConfigSpecs1201NoMinecraftClassesTest.class.getClassLoader().getResourceAsStream(internalName + ".class")) {
            assertNotNull(in, internalName);
            new ClassReader(in.readAllBytes()).accept(node, 0);
        }
        Set<String> out = new TreeSet<>();
        if (node.superName != null) out.add(node.superName);
        out.addAll(node.interfaces);
        for (org.objectweb.asm.tree.MethodNode m : node.methods) {
            if (!m.name.equals("<clinit>")) continue;
            for (org.objectweb.asm.tree.AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (in instanceof org.objectweb.asm.tree.MethodInsnNode c) out.add(c.owner);
                else if (in instanceof org.objectweb.asm.tree.FieldInsnNode f) {
                    out.add(f.owner);
                    if (f.desc.startsWith("L")) out.add(f.desc.substring(1, f.desc.length() - 1));
                } else if (in instanceof org.objectweb.asm.tree.TypeInsnNode t) out.add(t.desc);
                else if (in instanceof org.objectweb.asm.tree.LdcInsnNode l && l.cst instanceof org.objectweb.asm.Type t && t.getSort() == org.objectweb.asm.Type.OBJECT) out.add(t.getInternalName());
            }
        }
        return out;
    }

    /** The classes a class's constant pool names (class entries, and the classes in method type descriptors). */
    private static Set<String> classesNamedBy(String internalName) throws Exception {
        byte[] bytes;
        try (InputStream in = ConfigSpecs1201NoMinecraftClassesTest.class.getClassLoader().getResourceAsStream(internalName + ".class")) {
            assertNotNull(in, internalName);
            bytes = in.readAllBytes();
        }
        ClassReader r = new ClassReader(bytes);
        char[] buf = new char[r.getMaxStringLength()];
        Set<String> out = new TreeSet<>();
        for (int i = 1; i < r.getItemCount(); i++) {
            int at = r.getItem(i);
            if (at == 0) continue;
            int tag = bytes[at - 1];
            if (tag != 7 && tag != 16) continue; // CONSTANT_Class, CONSTANT_MethodType
            String text = r.readUTF8(at, buf);
            if (tag == 7 && !text.startsWith("[")) {
                out.add(text);
                continue;
            }
            for (int s = text.indexOf('L'); s >= 0; s = text.indexOf('L', s + 1)) {
                int e = text.indexOf(';', s);
                if (e < 0) break;
                String n = text.substring(s + 1, e);
                if (n.contains("/")) out.add(n);
                s = e;
            }
        }
        return out;
    }
}
