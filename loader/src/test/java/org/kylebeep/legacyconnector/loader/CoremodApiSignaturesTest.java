package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

/**
 * The coremod API has FML's own descriptors (read from Forge 1.7.10-10.13.4.1614 and 1.12.2-14.23.5.2860): a plugin that calls a method with another
 * return type fails with NoSuchMethodError, and the layer then applies none of its transformers.
 */
class CoremodApiSignaturesTest {
    private static Set<String> members(Path dir, String version, String cls) throws Exception {
        Path jar = dir.resolve(version + ".jar");
        EmbeddedJar.find("/META-INF/legacyconnector/coremod-api/" + version).extract(jar);
        try (ZipFile zip = new ZipFile(jar.toFile()); var in = zip.getInputStream(zip.getEntry(cls + ".class"))) {
            ClassNode n = new ClassNode();
            new ClassReader(in.readAllBytes()).accept(n, ClassReader.SKIP_CODE);
            Set<String> out = new HashSet<>();
            n.methods.forEach(m -> out.add(m.name + m.desc));
            n.fields.forEach(f -> out.add(f.name + ":" + f.desc));
            return out;
        }
    }

    private static void has(Set<String> members, String... wanted) {
        for (String w : wanted) assertTrue(members.contains(w), w);
    }

    @Test
    void theCoremodListsAreLists(@TempDir Path dir) throws Exception {
        for (String version : new String[] {"1.7.10", "1.6.4"}) {
            has(members(dir, version, "cpw/mods/fml/relauncher/CoreModManager"), "getReparseableCoremods()Ljava/util/List;",
                    "getLoadedCoremods()Ljava/util/List;", "getAccessTransformers()Ljava/util/List;", "mcDir:Ljava/io/File;");
        }
        has(members(dir, "1.12.2", "net/minecraftforge/fml/relauncher/CoreModManager"), "getReparseableCoremods()Ljava/util/List;",
                "getIgnoredMods()Ljava/util/List;", "getAccessTransformers()Ljava/util/List;", "getTransformers()Ljava/util/Map;", "mcDir:Ljava/io/File;");
    }

    @Test
    void forge1122sLogAndAccessTransformerEntry(@TempDir Path dir) throws Exception {
        has(members(dir, "1.12.2", "net/minecraftforge/fml/common/FMLLog"), "log:Lorg/apache/logging/log4j/Logger;");
        has(members(dir, "1.12.2", "net/minecraftforge/fml/common/asm/transformers/ModAccessTransformer"), "addJar(Ljava/util/jar/JarFile;Ljava/lang/String;)V",
                "FMLAT:Ljava/util/jar/Attributes$Name;");
    }
}
