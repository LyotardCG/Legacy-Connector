package org.kylebeep.legacyconnector.mixinplugin.late;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The real Mixin on methods that a mod replaces at the priority of the layer's hook and far above it, with and without the layer's plugin. */
class ReplacedTargetsMixinTest {
    private static final String PACKAGE = "org.kylebeep.legacyconnector.mixinplugin.late.replaced.";

    @Test
    void theHooksApplyAsFarAsTheModsBodyHasTheirPlace(@TempDir Path dir) throws Exception {
        String out = run(dir, "plugin.json", "mixinextras.init.mixins.json", "legacyconnector.mixins.json", "mod.json");
        for (String line : new String[] {"Same: 106 layer inject wrap5 value return ", "Higher: 205 layer return "}) assertTrue(out.contains(line), out);
        // a class that fails after its numbers were raised: the next one still gets its mixins in their own order (as without the plugin)
        assertTrue(out.contains("Broken: MixinTransformerError / InjectionError"), out);
        assertTrue(out.contains("After: 6 layer mod inject wrap5 value return "), out);
        assertTrue(!out.contains("cannot adjust"), out);
    }

    /** What the same mixins do without the layer's plugin: why the numbers are raised at all. */
    @Test
    void withoutThePluginMixinGivesUp(@TempDir Path dir) throws Exception {
        String out = run(dir, "mixinextras.init.mixins.json", "legacyconnector.mixins.json", "mod.json");
        for (String name : new String[] {"Same", "Higher"}) assertTrue(out.contains(name + ": MixinTransformerError / InvalidInjectionException"), out);
        assertTrue(out.contains("After: 6 layer mod inject wrap5 value return "), out);
    }

    private static String run(Path dir, String... configs) throws Exception {
        Path jar = Files.createDirectories(dir.resolve("jar"));
        put(jar, "META-INF/services/org.spongepowered.asm.service.IGlobalPropertyService", FixtureMixinService.Properties.class.getName());
        put(jar, "plugin.json", "{\"package\":\"" + PACKAGE + "none.compat\",\"plugin\":\"org.kylebeep.legacyconnector.mixinplugin.LegacyMixinPlugin\","
                + "\"compatibilityLevel\":\"JAVA_21\",\"mixins\":[]}");
        put(jar, "legacyconnector.mixins.json", config("layer", "HookMixin")); // the name the layer's own mixins are known by
        put(jar, "mod.json", config("mod", "SameOverwrite\",\"BrokenOverwrite\",\"HigherOverwrite\",\"BrokenMixin\",\"AfterMixin"));
        Path argFile = dir.resolve("args"); // the class path is longer than a Windows command line takes
        String cp = (jar + File.pathSeparator + System.getProperty("java.class.path")).replace('\\', '/');
        Files.writeString(argFile, "-Xmx256m\n-Dmixin.service=" + FixtureMixinService.class.getName() + "\n-cp\n\"" + cp + "\"\n");
        List<String> command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "@" + argFile,
                ReplacedTargetsRun.class.getName(), dir.resolve("out.class").toString()));
        command.addAll(List.of(configs));
        Path log = dir.resolve("log.txt");
        Process p = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        if (!p.waitFor(120, TimeUnit.SECONDS)) {
            p.destroyForcibly();
            throw new AssertionError("timed out: " + Files.readString(log));
        }
        return Files.readString(log);
    }

    private static String config(String folder, String mixins) {
        return "{\"package\":\"" + PACKAGE + folder + "\",\"required\":true,\"compatibilityLevel\":\"JAVA_21\",\"mixins\":[\"" + mixins
                + "\"],\"injectors\":{\"defaultRequire\":1}}";
    }

    private static void put(Path root, String name, String text) throws Exception {
        Path file = root.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }
}
