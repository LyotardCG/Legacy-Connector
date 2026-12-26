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
import org.objectweb.asm.Handle;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * {@code LivingRenderParts1144Mixin} sits in the render method of every living entity and its injectors are optional, so a wrong place would be skipped
 * without an error: the real Mixin and MixinExtras apply it to the game's own class, and a renderer without 1.14's parts must draw as if it were not there.
 */
class LivingRenderParts1144MixinTest {
    private static final String MODEL = "net/minecraft/client/model/EntityModel";
    @TempDir
    Path dir;

    @Test
    void everyInjectorAppliesAndAPlainRendererTakesTheOriginalCalls() throws Exception {
        Path out = dir.resolve("out.class");
        List<String> log = run(out);
        ClassNode node = new ClassNode();
        new ClassReader(Files.readAllBytes(out)).accept(node, 0);
        MethodNode render = node.methods.stream().filter(m -> m.name.equals("render") && m.desc.startsWith("(Lnet/minecraft/world/entity/LivingEntity;FF"))
                .findFirst().orElseThrow();

        List<String> handlers = new ArrayList<>(), direct = new ArrayList<>(), originals = new ArrayList<>();
        for (AbstractInsnNode in : render.instructions) {
            if (in instanceof MethodInsnNode c) {
                if (c.name.contains("$legacyconnector$")) handlers.add(c.name.replaceAll(".*\\$legacyconnector\\$|\\$mixinextras\\$.*", ""));
                else direct.add(c.owner + "." + c.name);
            } else if (in instanceof InvokeDynamicInsnNode d) {
                for (Object a : d.bsmArgs) if (a instanceof Handle h && h.getOwner().equals(node.name)) originals.addAll(calls(node, h));
            }
        }
        assertEquals(List.of("posed1144", "model1144", "layers1144"), handlers);
        // the three game calls are left only inside the operations handed to the handlers
        for (String call : List.of(MODEL + ".setupAnim", MODEL + ".renderToBuffer", "java/util/List.iterator")) {
            assertTrue(!direct.contains(call), call + " is still called past the handler");
            assertEquals(1, originals.stream().filter(call::equals).count(), call + " in " + originals);
        }

        // the captured locals: the partial ticks are the second float parameter (slot 3), the render type is the one the model is drawn with
        List<Integer> floats = new ArrayList<>();
        for (AbstractInsnNode in : render.instructions) {
            if (in instanceof MethodInsnNode c && c.owner.endsWith("/LocalFloatRefImpl") && c.name.equals("init")) floats.add(((VarInsnNode) c.getPrevious()).var);
        }
        assertEquals(List.of(3), floats);
        assertEquals(1, render.localVariables.stream().filter(v -> v.desc.equals("Lnet/minecraft/client/renderer/RenderType;")).count());

        assertTrue(log.contains("loaded=" + LivingRenderPartsRun.TARGET), log.toString());
        String untouched = ": original=1 arguments=true result=true pose=kept";
        for (String handler : List.of("posed1144", "model1144", "layers1144")) {
            assertTrue(log.contains("plain " + handler + untouched), log.toString());
            assertTrue(log.contains("plain " + handler + " set" + untouched), log.toString());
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

    private List<String> run(Path out) throws Exception {
        Path root = dir.resolve("root"), log = dir.resolve("log.txt"), argFile = dir.resolve("args");
        Path services = root.resolve("META-INF/services/org.spongepowered.asm.service.IGlobalPropertyService");
        Files.createDirectories(services.getParent());
        Files.writeString(services, FixtureMixinService.Properties.class.getName());
        Files.writeString(root.resolve("parts.json"), "{\"package\":\"org.kylebeep.legacyconnector.mixin\",\"compatibilityLevel\":\"JAVA_21\","
                + "\"mixins\":[\"LivingRenderParts1144Mixin\"]}");
        // the class path is longer than a Windows command line takes
        String cp = (root + File.pathSeparator + System.getProperty("java.class.path")).replace('\\', '/');
        Files.writeString(argFile, "-Xmx256m\n-Dmixin.service=" + FixtureMixinService.class.getName() + "\n-cp\n\"" + cp + "\"\n");
        Process p = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "@" + argFile, LivingRenderPartsRun.class.getName(),
                out.toString(), "parts.json").redirectErrorStream(true).redirectOutput(log.toFile()).start();
        if (!p.waitFor(120, TimeUnit.SECONDS)) {
            p.destroyForcibly();
            throw new AssertionError("timed out: " + Files.readString(log));
        }
        assertEquals(0, p.exitValue(), Files.readString(log, StandardCharsets.UTF_8));
        return Files.readAllLines(log, StandardCharsets.UTF_8);
    }
}
