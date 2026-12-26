package org.kylebeep.legacyconnector.mixinplugin.late;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * {@code CreativeTabGapsMixin} asks for no match ({@code require = 0}: a mod that rewrites the screen must not stop the game), so a place that moved
 * would only show as tabs without their blank slots. Here Mixin applies it to the game's own class, and both places have to be there.
 */
class CreativeTabGapsMixinTest {
    @Test
    void bothPlacesAreFoundInTheCreativeScreen(@TempDir Path dir) throws Exception {
        ClassNode screen = applied(dir);
        List<String> select = calls(screen, "selectTab");
        int items = select.indexOf("getDisplayItems"), gaps = indexOf(select, "gapsOnSelect");
        assertTrue(items >= 0 && gaps > items, select.toString());
        assertEquals("addAll", select.get(gaps + 1), select.toString());
        assertEquals(1, select.stream().filter(c -> c.contains("gapsOnSelect")).count());
        assertEquals(List.of(), select.subList(items + 1, gaps), "another call stands between the tab's stacks and the blank slots");

        List<String> refresh = calls(screen, "refreshCurrentTabContents");
        gaps = indexOf(refresh, "gapsOnRefresh");
        assertTrue(gaps >= 0, refresh.toString());
        assertEquals("addAll", refresh.get(gaps + 1), refresh.toString());
    }

    private static int indexOf(List<String> calls, String part) {
        for (int i = 0; i < calls.size(); i++) if (calls.get(i).contains(part)) return i;
        return -1;
    }

    /** The names of the methods the method calls, in order. */
    private static List<String> calls(ClassNode node, String method) {
        List<String> out = new ArrayList<>();
        for (MethodNode m : node.methods) {
            if (!m.name.equals(method)) continue;
            for (var insn : m.instructions) if (insn instanceof MethodInsnNode c) out.add(c.name);
        }
        return out;
    }

    private static ClassNode applied(Path dir) throws Exception {
        Path root = dir.resolve("root"), out = dir.resolve("out.class"), log = dir.resolve("log.txt"), argFile = dir.resolve("args");
        Path services = root.resolve("META-INF/services/org.spongepowered.asm.service.IGlobalPropertyService");
        Files.createDirectories(services.getParent());
        Files.writeString(services, FixtureMixinService.Properties.class.getName());
        Files.writeString(root.resolve("gaps.json"), "{\"package\":\"org.kylebeep.legacyconnector.mixin\",\"compatibilityLevel\":\"JAVA_21\","
                + "\"mixins\":[\"CreativeTabGapsMixin\"]}");
        // the class path is longer than a Windows command line takes
        String cp = (root + File.pathSeparator + System.getProperty("java.class.path")).replace('\\', '/');
        Files.writeString(argFile, "-Xmx256m\n-Dmixin.service=" + FixtureMixinService.class.getName() + "\n-cp\n\"" + cp + "\"\n");
        Process p = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "@" + argFile, GameMixinRun.class.getName(),
                out.toString(), "gaps.json", "net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen")
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        if (!p.waitFor(120, TimeUnit.SECONDS)) {
            p.destroyForcibly();
            throw new AssertionError("timed out: " + Files.readString(log));
        }
        assertEquals(0, p.exitValue(), Files.readString(log, StandardCharsets.UTF_8));
        ClassNode node = new ClassNode();
        new ClassReader(Files.readAllBytes(out)).accept(node, 0);
        return node;
    }
}
