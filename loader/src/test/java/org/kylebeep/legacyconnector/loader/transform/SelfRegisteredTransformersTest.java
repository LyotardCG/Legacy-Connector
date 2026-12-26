package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.EmbeddedJar;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.ClassReader;

/** An ordinary mod (no coremod) whose main class registers a class transformer while it loads: applied to the mods' classes before translation. */
class SelfRegisteredTransformersTest {
    // the loaded transformers keep their jars open, and Windows deletes no open file
    @TempDir(cleanup = CleanupMode.NEVER)
    Path temp;

    private LegacyJar jar(String pkg, String mainBody) throws Exception {
        Path api = temp.resolve("api.jar");
        if (!Files.exists(api)) EmbeddedJar.find("/META-INF/legacyconnector/coremod-api/1.7.10").extract(api);
        Path src = Files.createDirectories(temp.resolve("src-" + pkg));
        Path classes = Files.createDirectories(temp.resolve("classes-" + pkg));
        String main = """
                package %s;
                public class Main {
                    static { %s }
                }
                """.formatted(pkg, mainBody);
        String traits = """
                package %s;
                public class Traits { public static final java.util.Map<Class<?>, Class<?>> KNOWN = new java.util.HashMap<>(); }
                """.formatted(pkg);
        String transformer = """
                package %s;
                import org.objectweb.asm.*;
                import org.objectweb.asm.tree.*;
                public class ATransformer implements net.minecraft.launchwrapper.IClassTransformer {
                    public byte[] transform(String name, String transformed, byte[] bytes) {
                        if (bytes == null || !name.endsWith(".Tile")) return bytes;
                        ClassNode c = new ClassNode();
                        new ClassReader(bytes).accept(c, 0);
                        for (Class<?> k : Traits.KNOWN.keySet()) c.interfaces.add(k.getName().replace('.', '/'));
                        ClassWriter w = new ClassWriter(0);
                        c.accept(w);
                        return w.toByteArray();
                    }
                }
                """.formatted(pkg);
        List<String> args = new ArrayList<>(List.of("-proc:none", "-nowarn", "-cp", api + File.pathSeparator + System.getProperty("java.class.path"), "-d", classes.toString()));
        for (String[] f : new String[][] {{"Main", main}, {"Traits", traits}, {"ATransformer", transformer}, {"Tile", "package " + pkg + "; public class Tile {}"}}) {
            args.add(Files.writeString(src.resolve(f[0] + ".java"), f[1]).toString());
        }
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, args.toArray(String[]::new)));
        Path jar = temp.resolve(pkg + ".jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar)); var files = Files.list(classes.resolve(pkg))) {
            for (Path f : files.toList()) {
                out.putNextEntry(new JarEntry(pkg + "/" + f.getFileName()));
                out.write(Files.readAllBytes(f));
            }
        }
        LegacyJar j = new LegacyJar(jar);
        j.version = LegacyVersion.V1_7_10;
        return j;
    }

    private LegacyCoreModTransformers load(LegacyJar jar) throws Exception {
        return LegacyCoreModTransformers.load(List.of(jar), Files.createTempDirectory(temp, "cache-"), temp, "SERVER", null, jar.version);
    }

    @Test
    void itsTransformerAndItsConstantsAreUsedWithoutAnyCoremod() throws Exception {
        LegacyJar j = jar("plainmod", "((net.minecraft.launchwrapper.LaunchClassLoader) Main.class.getClassLoader()).registerTransformer(ATransformer.class.getName());"
                + " Traits.KNOWN.put(Runnable.class, Thread.class); System.exit(3);");
        LegacyCoreModTransformers t = load(j);
        assertFalse(t.isEmpty());
        byte[] tile = Files.readAllBytes(temp.resolve("classes-plainmod/plainmod/Tile.class"));
        assertArrayEquals(new String[] {"java/lang/Runnable"}, new ClassReader(t.apply("plainmod.Tile", tile)).getInterfaces());
    }

    @Test
    void aModThatRegistersNoneLoadsNoCoremodWorld() throws Exception {
        LegacyJar j = jar("quietmod", "");
        assertTrue(LegacyCoreModTransformers.holdsTransformer(j.path));
        assertTrue(load(j).isEmpty());
    }
}
