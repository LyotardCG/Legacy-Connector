package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.jar.Attributes;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TweakerOnlyJarsTest {
    @TempDir Path dir;

    private Path jar(String name, Map<String, String> manifest, String... entries) throws Exception {
        Manifest mf = new Manifest();
        mf.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        manifest.forEach((k, v) -> mf.getMainAttributes().putValue(k, v));
        Path p = dir.resolve(name);
        try (OutputStream out = Files.newOutputStream(p); JarOutputStream jar = new JarOutputStream(out, mf)) {
            for (String e : entries) {
                jar.putNextEntry(new ZipEntry(e));
                jar.write(new byte[] {1});
                jar.closeEntry();
            }
        }
        return p;
    }

    @Test
    void aBareTweakerIsNamedByItsTweakName() throws Exception {
        Path p = jar("fps.jar", Map.of("TweakClass", "example.fps.Tweaker", "TweakName", "ExampleFps"), "example/fps/Tweaker.class");
        assertEquals("ExampleFps", MixinOnlyJars.tweakerOnly(p));
    }

    @Test
    void coremodsModsAndMixinJarsAreNotTweakerOnly() throws Exception {
        assertNull(MixinOnlyJars.tweakerOnly(jar("core.jar", Map.of("TweakClass", "a.T", "FMLCorePlugin", "a.P"), "a/T.class")));
        assertNull(MixinOnlyJars.tweakerOnly(jar("mod.jar", Map.of("TweakClass", "a.T"), "a/T.class", "mcmod.info")));
        assertNull(MixinOnlyJars.tweakerOnly(jar("mixins.jar", Map.of("TweakClass", "org.spongepowered.asm.launch.MixinTweaker", "MixinConfigs", "a.json"), "a.json")));
        assertNull(MixinOnlyJars.tweakerOnly(jar("plain.jar", Map.of(), "a/A.class")));
    }
}
