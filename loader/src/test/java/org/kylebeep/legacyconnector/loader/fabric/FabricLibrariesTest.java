package org.kylebeep.legacyconnector.loader.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.LoaderFlags;
import org.kylebeep.legacyconnector.loader.resource.DataConverter1201;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.transform.NativeClasses1201;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** Libraries nested in 1.20.1 jars beside the ones installed for 1.21.1, and the data of 1.20.1 jars. */
class FabricLibrariesTest {
    private static final List<String> TINY = List.of("v1\tofficial\tintermediary\tmojang", "CLASS\ta\tnet/minecraft/class_2248\tnet/minecraft/world/level/block/Block",
            "METHOD\ta\t(La;)V\tc\tmethod_1\tplace");

    @BeforeEach
    void on() {
        Properties p = new Properties();
        p.setProperty(FabricLane.CONFIG_KEY, "true");
        FabricLane.configure(p);
    }

    @AfterEach
    void off() {
        FabricLane.configure(new Properties());
        System.clearProperty(FabricLane.CONNECTOR_LOCATIONS);
        LoaderFlags.FABRIC1201_MODS.clear();
        NativeClasses1201.setJars(List.of());
    }

    private static FabricNameTable table() {
        FabricNameTable t = new FabricNameTable();
        t.readTiny(TINY);
        return t;
    }

    private static byte[] bytes(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    /** An interface with {@code method_1(class_2248)}. */
    private static byte[] type(String name) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE, name, null, "java/lang/Object", null);
        w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "method_1", "(Lnet/minecraft/class_2248;)V", null, null).visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static byte[] mod(String id, String depends, String className, String nestedId, byte[] nested) throws Exception {
        String json = "{\"schemaVersion\":1,\"id\":\"" + id + "\",\"version\":\"1\",\"depends\":{" + depends + "}"
                + (nested == null ? "" : ",\"jars\":[{\"file\":\"META-INF/jars/" + nestedId + ".jar\"}]") + "}";
        return nested == null ? FabricTranslator.zip(Map.of("fabric.mod.json", bytes(json), className + ".class", type(className)))
                : FabricTranslator.zip(Map.of("fabric.mod.json", bytes(json), className + ".class", type(className), "META-INF/jars/" + nestedId + ".jar", nested));
    }

    private static final String OLD = "\"minecraft\":\"1.20.1\"", NOW = "\"minecraft\":\"1.21.1\"";

    private static FabricLane launch(Path mods) throws Exception {
        System.clearProperty(FabricLane.CONNECTOR_LOCATIONS);
        Files.write(mods.resolve("connector.jar"), FabricTranslator.zip(Map.of("META-INF/services/net.neoforged.neoforgespi.locating.IDependencyLocator",
                bytes("org.sinytra.connector.locator.X"), "mappings/mappings.tiny", bytes(String.join("\n", TINY)))));
        Files.write(mods.resolve("api.jar"), FabricTranslator.zip(Map.of("META-INF/neoforge.mods.toml", bytes("[[mods]]\nmodId=\"fabric_api\"\ndisplayName=\"Forgified Fabric API\"\n"))));
        FabricLane lane = new FabricLane(table());
        lane.collect(mods, true);
        List<Path> natives;
        try (var files = Files.list(mods)) {
            natives = files.filter(f -> f.toString().endsWith(".jar")).sorted().toList();
        }
        lane.run(mods.resolve("cache"), ShimIndex.empty(), natives, "test");
        return lane;
    }

    private static Map<String, byte[]> output() throws Exception {
        String folders = System.getProperty(FabricLane.CONNECTOR_LOCATIONS);
        assertNotNull(folders);
        try (var files = Files.list(Path.of(folders))) {
            return FabricTranslator.read(Files.readAllBytes(files.findFirst().orElseThrow()));
        }
    }

    @Test
    void anInstalledLibraryIsReadInMojangNamesAndTakesTheNestedOnesPlace(@TempDir Path mods) throws Exception {
        Path folder = Files.createDirectories(mods.resolve(FabricLane.FOLDER));
        Files.write(folder.resolve("mod.jar"), mod("mymod", OLD, "my/Thing", "somelib", mod("some-lib", OLD, "api/Lib", null, null)));
        Files.write(mods.resolve("lib.jar"), mod("lib-all", NOW, "api/All", "some-lib", mod("some-lib", NOW, "api/Lib", null, null)));
        FabricLane lane = launch(mods);
        assertEquals(List.of(), lane.notLoaded);
        for (String c : List.of("api/All", "api/Lib")) {
            NativeClasses1201.Info info = NativeClasses1201.info(c);
            assertNotNull(info, c);
            assertEquals(java.util.Set.of("place(Lnet/minecraft/world/level/block/Block;)V"), info.methods());
        }
        Map<String, byte[]> out = output();
        assertFalse(out.containsKey("META-INF/jars/somelib.jar"));
        assertFalse(new String(out.get("fabric.mod.json"), StandardCharsets.UTF_8).contains("somelib.jar"));
        assertTrue(lane.loaded.stream().anyMatch(l -> l.contains("some-lib") && l.contains("lib.jar is used")), lane.loaded.toString());

        // without it the nested one is translated and loaded: the cache does not hand out the jar that lacks it
        Files.delete(mods.resolve("lib.jar"));
        assertEquals(List.of(), launch(mods).notLoaded);
        assertTrue(output().containsKey("META-INF/jars/somelib.jar"));
    }

    @Test
    void aLibraryThatOnlyWorksInItsNewVersionMustBeInstalled(@TempDir Path mods) throws Exception {
        String id = "cardinal-components-base";
        Path folder = Files.createDirectories(mods.resolve(FabricLane.FOLDER));
        Files.write(folder.resolve("mod.jar"), mod("mymod", OLD, "my/Thing", id, mod(id, OLD, "api/Lib", null, null)));
        Files.write(folder.resolve("needs.jar"), mod("needs", OLD + ",\"fabric-language-kotlin\":\"*\"", "my/Needs", null, null));
        Files.write(folder.resolve("other.jar"), mod("other", OLD, "my/Other", null, null));
        FabricLane lane = launch(mods);
        assertEquals(2, lane.notLoaded.size(), lane.notLoaded.toString());
        assertTrue(lane.notLoaded.stream().anyMatch(l -> l.startsWith("mod.jar") && l.contains("Cardinal Components API") && l.contains("1.21.1")));
        assertTrue(lane.notLoaded.stream().anyMatch(l -> l.startsWith("needs.jar") && l.contains("Fabric Language Kotlin")));
        assertTrue(output().containsKey("my/Other.class"));

        // Kotlin's one build serves every version, so a copy in the lane's folder does
        Files.write(folder.resolve("kotlin.jar"), mod("fabric-language-kotlin", "", "kotlin/Unit", null, null));
        Files.write(mods.resolve("cca.jar"), mod("cardinal-components-api", NOW, "api/All", id, mod(id, NOW, "api/Lib", null, null)));
        assertEquals(List.of(), launch(mods).notLoaded);
    }

    @Test
    void aClassWhoseSuperclassTheInstalledLibraryDroppedIsNamed(@TempDir Path temp) throws Exception {
        NativeClasses1201.setJars(List.of(Files.write(temp.resolve("lib.jar"), mod("lib", NOW, "net/author/lib/api/Spell", null, null))));
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "my/Frost", null, "net/author/lib/internals/Filtered", new String[] {"net/author/lib/api/Spell"});
        w.visitField(Opcodes.ACC_PUBLIC, "block", "Lnet/minecraft/class_2248;", null, null).visitEnd();
        w.visitEnd();
        Path jar = Files.write(temp.resolve("mod.jar"), FabricTranslator.zip(Map.of("fabric.mod.json", bytes("{\"id\":\"mymod\",\"version\":\"1\"}"),
                "my/Frost.class", w.toByteArray())));
        FabricTranslator t = new FabricTranslator(ShimIndex.empty(), Files.createDirectory(temp.resolve("work")), table());
        t.add(jar);
        var r = t.translate(temp.resolve("out")).get(0);
        assertNull(r.failure);
        assertEquals(1, r.report.stream().filter(l -> l.contains("my.Frost cannot load") && l.contains("net.author.lib.internals.Filtered")).count(), r.report.toString());
    }

    @Test
    void aJarOfDataOnlyIsConverted(@TempDir Path temp) throws Exception {
        Path jar = Files.write(temp.resolve("pack.jar"), FabricTranslator.zip(Map.of("fabric.mod.json", bytes("{\"id\":\"pack\",\"version\":\"1\"}"),
                "data/my/recipes/a.json", bytes("{\"type\":\"minecraft:stonecutting\",\"ingredient\":{\"item\":\"minecraft:stone\"},\"result\":\"minecraft:stone\",\"count\":1}"))));
        FabricTranslator t = new FabricTranslator(ShimIndex.empty(), Files.createDirectory(temp.resolve("work")), table());
        t.add(jar);
        var r = t.translate(temp.resolve("out")).get(0);
        assertNull(r.failure);
        assertTrue(FabricTranslator.read(Files.readAllBytes(r.output)).containsKey("data/my/recipe/a.json"));
    }

    private static JsonObject recipe(String json) {
        var out = DataConverter1201.convert("data/my/recipes/a.json", bytes(json), new DataConverter1201.Stats());
        return JsonParser.parseString(new String(out.get(0).data(), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void conditionsAndNbtIngredientsOfFabricApi() {
        JsonObject r = recipe("{\"type\":\"minecraft:crafting_shapeless\",\"fabric:load_conditions\":[{\"condition\":\"fabric:not\",\"value\":{\"condition\":"
                + "\"fabric:any_mod_loaded\",\"values\":[\"x\"]}},{\"condition\":\"fabric:item_tags_populated\",\"values\":[\"c:x\"]}],\"ingredients\":["
                + "{\"fabric:type\":\"fabric:any\",\"ingredients\":[{\"fabric:type\":\"fabric:nbt\",\"base\":{\"item\":\"minecraft:iron_sword\"},\"nbt\":{\"Damage\":9},\"strict\":false}]},"
                + "{\"fabric:type\":\"fabric:nbt\",\"base\":{\"item\":\"my:gem\"},\"nbt\":\"{level:3}\",\"strict\":\"false\"},"
                + "{\"fabric:type\":\"fabric:nbt\",\"base\":{\"item\":\"my:gem\"},\"nbt\":\"{level:3}\"}],\"result\":{\"item\":\"minecraft:stone\"}}");
        var conditions = r.getAsJsonArray("fabric:load_conditions");
        assertEquals("fabric:any_mods_loaded", conditions.get(0).getAsJsonObject().getAsJsonObject("value").get("condition").getAsString());
        assertEquals("{\"condition\":\"fabric:tags_populated\",\"values\":[\"c:x\"],\"registry\":\"minecraft:item\"}", conditions.get(1).toString());
        var in = r.getAsJsonArray("ingredients");
        JsonObject sword = in.get(0).getAsJsonObject().getAsJsonArray("ingredients").get(0).getAsJsonObject();
        assertEquals("neoforge:components", sword.get("type").getAsString());
        assertEquals(9, sword.getAsJsonObject("components").get("minecraft:damage").getAsInt());
        assertEquals("fabric:custom_data", in.get(1).getAsJsonObject().get("fabric:type").getAsString());
        assertTrue(in.get(2).getAsJsonObject().get("strict").getAsBoolean());
        assertTrue(in.get(2).getAsJsonObject().getAsJsonObject("components").has("minecraft:custom_data"));
    }
}
