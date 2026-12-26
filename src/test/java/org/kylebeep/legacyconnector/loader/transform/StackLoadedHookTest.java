package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.mixinplugin.late.FixtureMixinService;
import org.kylebeep.legacyconnector.mixinplugin.late.StackLoadedRun;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A mod's injection into {@code ItemStack(CompoundTag)}, from the loader's rewrite to the game: the loader points it at {@code lc$loaded}, the layer's plugin knows
 * that before the class exists (so before {@code ItemStackNbt.loaded} asks for the first stack read), and the injection is in the class. Without such a mod the
 * answer is no.
 */
class StackLoadedHookTest implements Opcodes {
    private static final String MOD_CONFIG = "stackloaded.mixins.json";
    private static final String TAG = "(Lnet/minecraft/nbt/CompoundTag;)V";

    @Test
    void theHookIsKnownBeforeTheFirstStack(@TempDir Path dir) throws Exception {
        String owner = "Lnet/minecraft/world/item/ItemStack;";
        int i = 0;
        for (String source : List.of("1.16.5", "1.18.2", "1.20.1")) {
            for (String selector : List.of("<init>" + TAG, owner + "<init>" + TAG)) {
                Path run = Files.createDirectories(dir.resolve("run" + i++));
                ClassNode mixin = mixin(selector);
                Mixin1201.apply(mixin, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.forSource(source), new Mixin1201.Stats());
                ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
                mixin.accept(w);
                put(run, mixin.name + ".class", w.toByteArray());
                String out = run(run, "plugin.json", "layer.json", MOD_CONFIG);
                assertTrue(out.contains("hooked=true"), source + " " + selector + ": " + out);
                assertTrue(calls(run, "lc$loaded").stream().anyMatch(c -> c.endsWith("modsHook")), source + " " + selector + ": " + out);
            }
        }
    }

    @Test
    void withoutSuchAModNobodyAsksForTheOldForm(@TempDir Path dir) throws Exception {
        String out = run(dir, "plugin.json", "layer.json");
        assertTrue(out.contains("hooked=false"), out);
        assertEquals(List.of(), calls(dir, "lc$loaded"));
    }

    private static ClassNode mixin(String selector) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = "stackloaded/mixin/StackMixin";
        n.superName = "java/lang/Object";
        AnnotationNode target = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        target.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType("net/minecraft/world/item/ItemStack")))));
        n.invisibleAnnotations = new ArrayList<>(List.of(target));
        MethodNode hook = new MethodNode(ACC_PRIVATE, "modsHook", "(Lnet/minecraft/nbt/CompoundTag;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V", null, null);
        hook.instructions.add(new InsnNode(RETURN));
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "RETURN"));
        AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector)), "at", new ArrayList<Object>(List.of(at))));
        hook.visibleAnnotations = new ArrayList<>(List.of(inject));
        n.methods.add(hook);
        return n;
    }

    private static List<String> calls(Path dir, String method) throws Exception {
        ClassNode node = new ClassNode();
        new ClassReader(Files.readAllBytes(dir.resolve("out.class"))).accept(node, 0);
        MethodNode m = node.methods.stream().filter(x -> x.name.equals(method)).findFirst().orElseThrow();
        List<String> out = new ArrayList<>();
        for (var i : m.instructions) if (i instanceof MethodInsnNode c) out.add(c.name);
        return out;
    }

    private static String run(Path dir, String... configs) throws Exception {
        put(dir, "META-INF/legacyconnector/provenance.json", "{\"mods\":[{\"id\":\"stackloaded\"}]}");
        put(dir, "META-INF/services/org.spongepowered.asm.service.IGlobalPropertyService", FixtureMixinService.Properties.class.getName());
        put(dir, "plugin.json", "{\"package\":\"stackloaded.none\",\"plugin\":\"org.kylebeep.legacyconnector.mixinplugin.LegacyMixinPlugin\","
                + "\"compatibilityLevel\":\"JAVA_21\",\"mixins\":[]}");
        put(dir, "layer.json", "{\"package\":\"org.kylebeep.legacyconnector.mixin\",\"compatibilityLevel\":\"JAVA_21\","
                + "\"mixins\":[\"LegacyItemStackLoadedMixin\"],\"injectors\":{\"defaultRequire\":1}}");
        put(dir, MOD_CONFIG, "{\"package\":\"stackloaded.mixin\",\"required\":false,\"compatibilityLevel\":\"JAVA_21\",\"mixins\":[\"StackMixin\"],"
                + "\"injectors\":{\"defaultRequire\":0}}");
        // the class path is longer than a Windows command line takes
        Path argFile = dir.resolve("args");
        String cp = (dir + File.pathSeparator + System.getProperty("java.class.path")).replace('\\', '/');
        Files.writeString(argFile, "-Xmx256m\n-Dmixin.service=" + FixtureMixinService.class.getName() + "\n-cp\n\"" + cp + "\"\n");
        List<String> command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "@" + argFile,
                StackLoadedRun.class.getName(), dir.resolve("out.class").toString()));
        command.addAll(List.of(configs));
        Path log = dir.resolve("log.txt");
        Process p = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        if (!p.waitFor(120, TimeUnit.SECONDS)) {
            p.destroyForcibly();
            throw new AssertionError("timed out: " + Files.readString(log));
        }
        return Files.readString(log);
    }

    private static void put(Path root, String name, String text) throws Exception {
        put(root, name, text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static void put(Path root, String name, byte[] data) throws Exception {
        Path file = root.resolve(name);
        Files.createDirectories(file.getParent());
        Files.write(file, data);
    }
}
