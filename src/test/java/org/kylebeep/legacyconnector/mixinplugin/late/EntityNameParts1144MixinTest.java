package org.kylebeep.legacyconnector.mixinplugin.late;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import org.objectweb.asm.Handle;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** {@code EntityNameParts1144Mixin}, applied by the real Mixin to the game's entity renderer: both optional injectors find their place. */
class EntityNameParts1144MixinTest {
    @TempDir
    Path dir;

    @Test
    void theNameIsAskedForAndDrawnThroughTheHandlers() throws Exception {
        ClassNode node = applied();
        MethodNode render = node.methods.stream().filter(m -> m.name.equals("render") && m.desc.startsWith("(Lnet/minecraft/world/entity/Entity;FF"))
                .findFirst().orElseThrow();
        List<String> handlers = new ArrayList<>(), direct = new ArrayList<>(), originals = new ArrayList<>();
        for (AbstractInsnNode in : render.instructions) {
            if (in instanceof MethodInsnNode c) {
                if (c.name.contains("$legacyconnector$")) handlers.add(c.name.replaceAll(".*\\$legacyconnector\\$|\\$mixinextras\\$.*", ""));
                else direct.add(c.name);
            } else if (in instanceof InvokeDynamicInsnNode d) {
                for (Object a : d.bsmArgs) if (a instanceof Handle h && h.getOwner().equals(node.name)) originals.addAll(calls(node, h));
            }
        }
        assertTrue(handlers.containsAll(List.of("asksOldName", "oldName")), handlers.toString());
        for (String call : List.of("shouldShowName", "renderNameTag")) {
            assertFalse(direct.contains(call), call);
            assertTrue(originals.stream().anyMatch(o -> o.endsWith("." + call)), originals.toString());
        }
    }

    private static List<String> calls(ClassNode node, Handle h) {
        List<String> out = new ArrayList<>();
        for (MethodNode m : node.methods) {
            if (!m.name.equals(h.getName()) || !m.desc.equals(h.getDesc())) continue;
            for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) out.add(c.owner + "." + c.name);
        }
        return out;
    }

    private ClassNode applied() throws Exception {
        Path root = dir.resolve("root"), out = dir.resolve("out.class"), log = dir.resolve("log.txt"), argFile = dir.resolve("args");
        Path services = root.resolve("META-INF/services/org.spongepowered.asm.service.IGlobalPropertyService");
        Files.createDirectories(services.getParent());
        Files.writeString(services, FixtureMixinService.Properties.class.getName());
        Files.writeString(root.resolve("name.json"), "{\"package\":\"org.kylebeep.legacyconnector.mixin\",\"compatibilityLevel\":\"JAVA_21\","
                + "\"mixins\":[\"EntityNameParts1144Mixin\"]}");
        // the class path is longer than a Windows command line takes
        String cp = (root + File.pathSeparator + System.getProperty("java.class.path")).replace('\\', '/');
        Files.writeString(argFile, "-Xmx256m\n-Dmixin.service=" + FixtureMixinService.class.getName() + "\n-cp\n\"" + cp + "\"\n");
        Process p = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "@" + argFile, GameMixinRun.class.getName(),
                out.toString(), "name.json", "net.minecraft.client.renderer.entity.EntityRenderer").redirectErrorStream(true).redirectOutput(log.toFile()).start();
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
