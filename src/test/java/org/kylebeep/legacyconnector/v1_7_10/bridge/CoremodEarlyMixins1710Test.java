package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import net.neoforged.fml.loading.FMLPaths;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import testmod1710.ConfigInGetMixins1710;

/** A coremod is asked for its early mixins once, before its data is injected: mods read their config files in that call. */
class CoremodEarlyMixins1710Test {
    @Test
    void theCoremodIsAskedForItsMixinsFirst(@TempDir Path dir) throws Exception {
        FMLPaths.loadAbsolutePaths(dir);
        Path list = dir.resolve("mod/META-INF/legacyconnector-coremod.txt");
        Files.createDirectories(list.getParent());
        Files.writeString(list, ConfigInGetMixins1710.class.getName() + "\n1.7.10\n");
        var field = CoreModPlugins.class.getDeclaredField("ran");
        field.setAccessible(true);
        boolean ran = field.getBoolean(null);
        field.setBoolean(null, false);
        ConfigInGetMixins1710.CALLS.clear();
        try (var loader = new URLClassLoader(new URL[] {dir.resolve("mod").toUri().toURL()}, getClass().getClassLoader())) {
            CoreModPlugins.runAll(loader);
        } finally {
            field.setBoolean(null, ran);
        }
        assertEquals(List.of("getMixins", "injectData"), ConfigInGetMixins1710.CALLS);
        assertEquals(Set.of(ConfigInGetMixins1710.class.getName()), ConfigInGetMixins1710.loaded);
    }
}
