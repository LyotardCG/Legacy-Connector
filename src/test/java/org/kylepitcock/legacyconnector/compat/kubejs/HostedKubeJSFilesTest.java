package org.kylepitcock.legacyconnector.compat.kubejs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.locating.IModFile;
import org.junit.jupiter.api.Test;

/** A hosted KubeJS does not see the plugin list of a native mod's file (the layer's own jar names a native 1.21.1 KubeJS plugin). */
class HostedKubeJSFilesTest {
    /** A mod file holding one mod; findResource answers the joined path. */
    private static IModFile file(String modId) {
        IModInfo info = (IModInfo) Proxy.newProxyInstance(IModInfo.class.getClassLoader(), new Class<?>[] {IModInfo.class},
                (p, m, a) -> m.getName().equals("getModId") ? modId : null);
        return (IModFile) Proxy.newProxyInstance(IModFile.class.getClassLoader(), new Class<?>[] {IModFile.class}, (p, m, a) -> switch (m.getName()) {
            case "getModInfos" -> List.of(info);
            case "findResource" -> Path.of(String.join("/", (String[]) a[0]));
            default -> null;
        });
    }

    private static final Set<String> LEGACY = Set.of("kubejs", "somelegacymod");

    @Test
    void aNativeFilesPluginListIsAbsent() {
        Path found = HostedKubeJSFiles.findResource(file("legacyconnector"), LEGACY::contains, "kubejs.plugins.txt");
        assertEquals(Path.of("META-INF/legacyconnector-hidden/kubejs.plugins.txt"), found);
        assertEquals(Path.of("META-INF/legacyconnector-hidden/kubejs.classfilter.txt"),
                HostedKubeJSFiles.findResource(file("somenativemod"), LEGACY::contains, "kubejs.classfilter.txt"));
    }

    @Test
    void aTranslatedFilesPluginListAndOtherResourcesAnswerAsBefore() {
        assertEquals(Path.of("kubejs.plugins.txt"), HostedKubeJSFiles.findResource(file("kubejs"), LEGACY::contains, "kubejs.plugins.txt"));
        assertEquals(Path.of("kubejs.plugins.txt"), HostedKubeJSFiles.findResource(file("somelegacymod"), LEGACY::contains, "kubejs.plugins.txt"));
        assertEquals(Path.of("META-INF/mods.toml"), HostedKubeJSFiles.findResource(file("legacyconnector"), LEGACY::contains, "META-INF", "mods.toml"));
    }
}
