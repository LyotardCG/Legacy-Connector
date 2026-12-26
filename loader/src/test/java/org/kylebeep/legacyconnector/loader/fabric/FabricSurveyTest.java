package org.kylebeep.legacyconnector.loader.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.tools.GapFabric;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** The offline link check of Fabric jars (the compatibility probe's "1.20.1 Fabric"), with a game, a Connector and a Fabric API of a few classes made here. */
class FabricSurveyTest {
    private static final String INNER = "META-INF/jars/inner.jar";

    private static byte[] cls(String name, String... methods) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        for (String m : methods) {
            var v = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, m, "()V", null, null);
            v.visitCode();
            v.visitInsn(Opcodes.RETURN);
            v.visitMaxs(0, 0);
            v.visitEnd();
        }
        w.visitEnd();
        return w.toByteArray();
    }

    /** A class whose only method calls {@code owner.name()V} for each of the calls. */
    private static byte[] caller(String name, String... calls) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        var m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", "()V", null, null);
        m.visitCode();
        for (String c : calls) m.visitMethodInsn(Opcodes.INVOKESTATIC, c.substring(0, c.indexOf('.')), c.substring(c.indexOf('.') + 1), "()V", false);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static byte[] text(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] mod(String id, String minecraft, String depends, Map<String, byte[]> files) throws Exception {
        Map<String, byte[]> e = new LinkedHashMap<>();
        e.put("fabric.mod.json", text("{\"schemaVersion\":1,\"id\":\"" + id + "\",\"version\":\"1.0\",\"depends\":{\"minecraft\":\"" + minecraft + "\",\"fabricloader\":\">=0.14\"" + depends + "}"
                + (files.containsKey(INNER) ? ",\"jars\":[{\"file\":\"" + INNER + "\"}]" : "") + "}"));
        e.putAll(files);
        return FabricTranslator.zip(e);
    }

    private static Path write(Path file, byte[] data) throws Exception {
        Files.createDirectories(file.getParent());
        return Files.write(file, data);
    }

    @Test
    void everyJarHasAnAnswerAndOnlyWhatNobodyProvidesIsMissing(@TempDir Path dir) throws Exception {
        Path game = write(dir.resolve("game/game.jar"), FabricTranslator.zip(Map.of("net/minecraft/server/Bootstrap.class", cls("net/minecraft/server/Bootstrap", "bootStrap"))));
        Path connector = write(dir.resolve("mods/connector.jar"), FabricTranslator.zip(Map.of(
                "META-INF/MANIFEST.MF", text("Manifest-Version: 1.0\r\nAutomatic-Module-Name: org.sinytra.connector\r\nFabric-Loader-Version: 0.18.4\r\n\r\n"),
                "net/fabricmc/loader/api/Loader.class", cls("net/fabricmc/loader/api/Loader", "get"))));
        byte[] module = FabricTranslator.zip(Map.of("net/fabricmc/fabric/api/Events.class", cls("net/fabricmc/fabric/api/Events", "listen")));
        Path api = write(dir.resolve("mods/api.jar"), FabricTranslator.zip(Map.of("META-INF/neoforge.mods.toml", text("modLoader=\"javafml\"\n"), "META-INF/jars/events.jar", module)));

        byte[] inner = mod("innerlib", "~1.20", "", Map.of("in/Lib.class", caller("in/Lib", "net/minecraft/server/Bootstrap.goneInside")));
        Map<String, byte[]> good = new LinkedHashMap<>();
        good.put("a/A.class", caller("a/A", "net/minecraft/server/Bootstrap.bootStrap", "net/minecraft/server/Bootstrap.gone", "net/fabricmc/loader/api/Loader.get",
                "net/fabricmc/fabric/api/Events.listen", "in/Lib.run", "b/B.run"));
        good.put(INNER, inner);
        List<Path> jars = List.of(
                write(dir.resolve("set/a.jar"), mod("mod-a", "~1.20", ",\"modb\":\"*\",\"innerlib\":\"*\",\"absent-lib\":\"*\"", good)),
                write(dir.resolve("set/b.jar"), mod("modb", "~1.20", "", Map.of("b/B.class", caller("b/B", "net/minecraft/server/Bootstrap.bootStrap")))),
                write(dir.resolve("set/forge.jar"), mod("both", "~1.20", "", Map.of("META-INF/mods.toml", text("modLoader=\"javafml\"\n")))),
                write(dir.resolve("set/other.jar"), mod("other", "~1.16", "", Map.of())),
                write(dir.resolve("set/nojson.jar"), FabricTranslator.zip(Map.of("x.txt", text("x")))));

        FabricNameTable names = new FabricNameTable();
        names.read(new BufferedReader(new StringReader("c\tnet/minecraft/class_1297\tnet/minecraft/world/entity/Entity\n")));
        FabricSurvey survey = new FabricSurvey(FabricSource.MC_1_20_1, List.of(connector, api), Files.createDirectories(dir.resolve("work"))).table(names);
        assertTrue(survey.complete());
        assertFalse(new FabricSurvey(FabricSource.MC_1_20_1, List.of(connector), Files.createDirectories(dir.resolve("work2"))).complete());
        Path report = dir.resolve("report.txt");
        GapFabric.report(survey, jars, game.toString(), GameCode.NONE, ShimIndex.empty(), Files.createDirectories(dir.resolve("out")), report, "test\n");

        Map<String, List<String>> status = Files.readAllLines(dir.resolve("report.txt.status.tsv")).stream().map(l -> l.split("\t", 3))
                .filter(c -> !c[1].equals("lost")).collect(Collectors.groupingBy(c -> c[0], Collectors.mapping(c -> c[1], Collectors.toList())));
        assertEquals(Map.of("a.jar", List.of("needs"), "forge.jar", List.of("refused"), "other.jar", List.of("version"), "nojson.jar", List.of("refused")), status);
        assertTrue(Files.readString(dir.resolve("report.txt.status.tsv")).contains("a.jar\tneeds\tabsent-lib"));

        List<String> detail = Files.readAllLines(dir.resolve("report.txt.detail.tsv")), missing = new ArrayList<>(), refs = new ArrayList<>();
        for (String l : detail) {
            String[] c = l.split("\t");
            if (c.length > 1 && c[1].equals("refs")) refs.add(c[0]);
            else if (!l.startsWith("#") && !l.contains("org/kylebeep/")) missing.add(l); // the layer itself is not among the targets here
        }
        assertTrue(refs.containsAll(List.of("a.jar", "b.jar")) && refs.size() == 2, "a row of references only for a jar that was checked: " + detail);
        assertTrue(missing.stream().anyMatch(l -> l.startsWith("a.jar") && l.contains("gone") && !l.contains("goneInside")), detail.toString());
        assertTrue(missing.stream().anyMatch(l -> l.startsWith("a.jar") && l.contains("goneInside")), "the jar inside counts as the mod's code: " + detail);
        assertTrue(missing.stream().noneMatch(l -> l.contains("fabricmc") || l.contains("bootStrap") || l.contains("b/B") || l.contains("in/Lib")), detail.toString());
    }
}
