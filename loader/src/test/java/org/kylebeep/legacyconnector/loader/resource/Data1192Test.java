package org.kylebeep.legacyconnector.loader.resource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Hand-written samples shaped like the files of real Forge 1.19.2 jars, converted to what Forge 1.20.1 read (the input of {@link DataConverter1201}). */
class Data1192Test {
    private static JsonElement convert(String path, String json, DataConverter1201.Stats stats) {
        byte[] out = Data1192.convert(path, json.getBytes(StandardCharsets.UTF_8), stats);
        return JsonParser.parseString(new String(out, StandardCharsets.UTF_8));
    }

    private static JsonElement convert(String path, String json) {
        return convert(path, json, new DataConverter1201.Stats());
    }

    private static void same(String expected, JsonElement actual) {
        assertEquals(JsonParser.parseString(expected), actual);
    }

    /** A pool's fallback of its own namespace that the jar does not ship: a missing id added nothing up to 1.19.2, a dangling reference fails 1.19.3+. */
    @Test
    void aMissingFallbackPoolOfTheModBecomesEmpty() {
        Map<String, byte[]> in = new java.util.LinkedHashMap<>();
        in.put("data/m/worldgen/template_pool/ruins/up.json", "{\"name\":\"m:ruins/up\",\"fallback\":\"m:ruins/up_cap\",\"elements\":[]}".getBytes(StandardCharsets.UTF_8));
        in.put("data/m/worldgen/template_pool/ruins/down.json", "{\"fallback\":\"m:ruins/cap\",\"elements\":[]}".getBytes(StandardCharsets.UTF_8));
        in.put("data/m/worldgen/template_pool/ruins/cap.json", "{\"fallback\":\"minecraft:empty\",\"elements\":[]}".getBytes(StandardCharsets.UTF_8));
        in.put("data/m/worldgen/template_pool/ruins/side.json", "{\"fallback\":\"other:pools/end\",\"elements\":[]}".getBytes(StandardCharsets.UTF_8));
        DataConverter1201.Stats stats = new DataConverter1201.Stats();
        Map<String, byte[]> out = Data1192.convertAll(in, java.util.List.of(), stats);
        java.util.function.Function<String, String> fallback = n -> JsonParser.parseString(new String(out.get(n), StandardCharsets.UTF_8)).getAsJsonObject().get("fallback").getAsString();
        assertEquals("minecraft:empty", fallback.apply("data/m/worldgen/template_pool/ruins/up.json"));
        assertEquals("m:ruins/cap", fallback.apply("data/m/worldgen/template_pool/ruins/down.json"), "a pool the jar ships stays");
        assertEquals("other:pools/end", fallback.apply("data/m/worldgen/template_pool/ruins/side.json"), "another namespace may be shipped elsewhere");
        assertEquals(1, stats.counts.get("1192_pool_fallback_missing"));
    }

    @Test
    void smithingBecomesSmithingTransformWithAnEmptyTemplate() {
        DataConverter1201.Stats stats = new DataConverter1201.Stats();
        same("""
                {"type":"minecraft:smithing_transform","template":[],"base":{"item":"m:steel_sword"},"addition":{"tag":"forge:ingots/netherite"},
                 "result":{"item":"m:netherite_steel_sword"}}
                """, convert("data/m/recipes/smithing/sword.json", """
                {"type":"minecraft:smithing","base":{"item":"m:steel_sword"},"addition":{"tag":"forge:ingots/netherite"},"result":{"item":"m:netherite_steel_sword"}}
                """, stats));
        assertEquals(1, stats.counts.get("1192_smithing"));
    }

    @Test
    void smithingInsideAConditionalRecipeIsConverted() {
        JsonObject out = convert("data/m/recipes/x.json", """
                {"type":"forge:conditional","recipes":[{"conditions":[{"type":"forge:mod_loaded","modid":"other"}],
                 "recipe":{"type":"minecraft:smithing","base":{"item":"a:b"},"addition":{"item":"a:c"},"result":{"item":"a:d","count":1}}}]}
                """).getAsJsonObject();
        JsonObject recipe = out.getAsJsonArray("recipes").get(0).getAsJsonObject().getAsJsonObject("recipe");
        assertEquals("minecraft:smithing_transform", recipe.get("type").getAsString());
        assertTrue(recipe.getAsJsonArray("template").isEmpty());
        assertEquals("a:d", recipe.getAsJsonObject("result").get("item").getAsString());
    }

    @Test
    void otherRecipesAreLeftAlone() {
        String json = "{\"type\":\"minecraft:crafting_shaped\",\"pattern\":[\"#\"],\"key\":{\"#\":{\"item\":\"minecraft:stick\"}},\"result\":{\"item\":\"m:a\"}}";
        byte[] in = json.getBytes(StandardCharsets.UTF_8);
        assertSame(in, Data1192.convert("data/m/recipes/a.json", in, new DataConverter1201.Stats()));
        // a smithing_transform recipe (multi-version jars) keeps its template
        same("{\"type\":\"minecraft:smithing_transform\",\"template\":{\"item\":\"minecraft:netherite_upgrade_smithing_template\"},\"base\":{\"item\":\"a:b\"},"
                        + "\"addition\":{\"item\":\"a:c\"},\"result\":{\"item\":\"a:d\"}}",
                convert("data/m/recipes/b.json", "{\"type\":\"minecraft:smithing_transform\",\"template\":{\"item\":\"minecraft:netherite_upgrade_smithing_template\"},"
                        + "\"base\":{\"item\":\"a:b\"},\"addition\":{\"item\":\"a:c\"},\"result\":{\"item\":\"a:d\"}}"));
    }

    @Test
    void alternativeConditionIsAnyOf() {
        same("""
                {"type":"minecraft:block","pools":[{"rolls":1,"entries":[{"type":"minecraft:item","name":"m:leaves","conditions":[
                 {"condition":"minecraft:any_of","terms":[{"condition":"minecraft:match_tool","predicate":{"items":["minecraft:shears"]}},
                  {"condition":"alternative_not_this","x":1}]}]}]}]}
                """, convert("data/m/loot_tables/blocks/leaves.json", """
                {"type":"minecraft:block","pools":[{"rolls":1,"entries":[{"type":"minecraft:item","name":"m:leaves","conditions":[
                 {"condition":"minecraft:alternative","terms":[{"condition":"minecraft:match_tool","predicate":{"items":["minecraft:shears"]}},
                  {"condition":"alternative_not_this","x":1}]}]}]}]}
                """));
        // global loot modifiers and predicate files (a list at the root) too
        same("[{\"condition\":\"minecraft:any_of\",\"terms\":[]}]", convert("data/m/predicates/p.json", "[{\"condition\":\"alternative\",\"terms\":[]}]"));
        same("{\"conditions\":[{\"condition\":\"minecraft:any_of\",\"terms\":[]}],\"type\":\"m:add\"}",
                convert("data/m/loot_modifiers/a.json", "{\"conditions\":[{\"condition\":\"minecraft:alternative\",\"terms\":[]}],\"type\":\"m:add\"}"));
    }

    @Test
    void biomePrecipitationBecomesHasPrecipitation() {
        same("{\"temperature\":0.5,\"downfall\":0.5,\"has_precipitation\":true,\"effects\":{}}",
                convert("data/m/worldgen/biome/a.json", "{\"precipitation\":\"rain\",\"temperature\":0.5,\"downfall\":0.5,\"effects\":{}}"));
        same("{\"temperature\":-0.5,\"has_precipitation\":true}", convert("data/m/worldgen/biome/b.json", "{\"precipitation\":\"snow\",\"temperature\":-0.5}"));
        same("{\"temperature\":2.0,\"has_precipitation\":false}", convert("data/m/worldgen/biome/c.json", "{\"precipitation\":\"none\",\"temperature\":2.0}"));
        // a biome tag of the same name is not a biome
        same("{\"values\":[\"m:a\"]}", convert("data/m/tags/worldgen/biome/a.json", "{\"values\":[\"m:a\"]}"));
    }

    @Test
    void placedBlockConditionsBecomeOneLocationList() {
        JsonObject out = convert("data/m/advancements/place.json", """
                {"criteria":{"place":{"trigger":"minecraft:placed_block","conditions":{"block":"minecraft:campfire","state":{"lit":"true"},
                 "location":{"dimension":"minecraft:overworld"},"item":{"items":["minecraft:campfire"]}}}}}
                """).getAsJsonObject();
        same("""
                {"location":[
                 {"condition":"minecraft:block_state_property","block":"minecraft:campfire","properties":{"lit":"true"}},
                 {"condition":"minecraft:location_check","predicate":{"dimension":"minecraft:overworld"}},
                 {"condition":"minecraft:match_tool","predicate":{"items":["minecraft:campfire"]}}]}
                """, out.getAsJsonObject("criteria").getAsJsonObject("place").get("conditions"));
    }

    @Test
    void itemUsedOnBlockConditionsBecomeOneLocationList() {
        JsonObject out = convert("data/m/advancements/use.json", """
                {"criteria":{"use":{"trigger":"minecraft:item_used_on_block","conditions":{"player":{"type_specific":{"type":"player","gamemode":"survival"}},
                 "location":{"block":{"blocks":["m:altar"]}},"item":{"tag":"m:keys"}}}}}
                """).getAsJsonObject();
        same("""
                {"player":{"type_specific":{"type":"player","gamemode":"survival"}},"location":[
                 {"condition":"minecraft:location_check","predicate":{"block":{"blocks":["m:altar"]}}},
                 {"condition":"minecraft:match_tool","predicate":{"tag":"m:keys"}}]}
                """, out.getAsJsonObject("criteria").getAsJsonObject("use").get("conditions"));
        // the 1.20 form (a list already) is untouched
        String modern = "{\"criteria\":{\"u\":{\"trigger\":\"minecraft:item_used_on_block\",\"conditions\":{\"location\":[{\"condition\":\"minecraft:match_tool\",\"predicate\":{}}]}}}}";
        byte[] in = modern.getBytes(StandardCharsets.UTF_8);
        assertSame(in, Data1192.convert("data/m/advancements/u.json", in, new DataConverter1201.Stats()));
    }

    @Test
    void stateWithoutBlockIsALocationCheck() {
        JsonObject cond = JsonParser.parseString("{\"state\":{\"age\":\"7\"}}").getAsJsonObject();
        assertTrue(Data1192.locationTrigger(cond));
        same("{\"location\":[{\"condition\":\"minecraft:location_check\",\"predicate\":{\"block\":{\"state\":{\"age\":\"7\"}}}}]}", cond);
    }

    @Test
    void removedVanillaTagIsRenamedInReferencesAndPaths() {
        same("{\"values\":[\"#minecraft:replaceable_by_trees\",\"m:x\"]}",
                convert("data/m/tags/blocks/r.json", "{\"values\":[\"#minecraft:replaceable_plants\",\"m:x\"]}"));
        same("{\"type\":\"minecraft:matching_block_tag\",\"tag\":\"minecraft:replaceable_by_trees\"}",
                convert("data/m/worldgen/configured_feature/t.json", "{\"type\":\"minecraft:matching_block_tag\",\"tag\":\"minecraft:replaceable_plants\"}"));
        assertEquals("data/minecraft/tags/blocks/replaceable_by_trees.json", Data1192.mapPath("data/minecraft/tags/blocks/replaceable_plants.json"));
        assertEquals("data/m/tags/blocks/replaceable_plants.json", Data1192.mapPath("data/m/tags/blocks/replaceable_plants.json"));
        // a jar shipping both files: one merged tag
        Map<String, byte[]> in = new LinkedHashMap<>();
        in.put("data/minecraft/tags/blocks/replaceable_by_trees.json", "{\"values\":[\"m:a\"]}".getBytes(StandardCharsets.UTF_8));
        in.put("data/minecraft/tags/blocks/replaceable_plants.json", "{\"replace\":false,\"values\":[\"m:b\",\"m:a\"]}".getBytes(StandardCharsets.UTF_8));
        Map<String, byte[]> out = Data1192.convertAll(in, List.of(), new DataConverter1201.Stats());
        assertEquals(1, out.size());
        same("{\"values\":[\"m:a\",\"m:b\"]}", JsonParser.parseString(new String(out.get("data/minecraft/tags/blocks/replaceable_by_trees.json"), StandardCharsets.UTF_8)));
    }

    @Test
    void legacyUnicodeFontProviderIsTheUnifontReference() {
        same("{\"providers\":[{\"type\":\"bitmap\",\"file\":\"m:font/x.png\",\"ascent\":7,\"chars\":[\"a\"]},{\"type\":\"reference\",\"id\":\"minecraft:include/unifont\"}]}",
                convert("assets/m/font/x.json", "{\"providers\":[{\"type\":\"bitmap\",\"file\":\"m:font/x.png\",\"ascent\":7,\"chars\":[\"a\"]},"
                        + "{\"type\":\"legacy_unicode\",\"sizes\":\"minecraft:font/glyph_sizes.bin\",\"template\":\"minecraft:font/unicode_page_%s.png\"}]}"));
        // a mod's own unicode pages cannot be read by 1.20: the provider goes
        same("{\"providers\":[]}", convert("assets/m/font/y.json",
                "{\"providers\":[{\"type\":\"legacy_unicode\",\"sizes\":\"m:font/sizes.bin\",\"template\":\"m:font/page_%s.png\"}]}"));
    }

    @Test
    void assetsOtherThanFontsAreNotTouchedByTheFileStep() {
        byte[] in = "{\"textures\":{\"all\":\"m:blocks/x\"}}".getBytes(StandardCharsets.UTF_8);
        assertSame(in, Data1192.convert("assets/m/models/block/x.json", in, new DataConverter1201.Stats()));
    }

    // ---- atlas ----------------------------------------------------------------------------------------------------------------

    private static byte[] png(int w, int h) {
        byte[] b = new byte[33];
        byte[] sig = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 13, 'I', 'H', 'D', 'R'};
        System.arraycopy(sig, 0, b, 0, sig.length);
        b[16] = (byte) (w >>> 24); b[17] = (byte) (w >>> 16); b[18] = (byte) (w >>> 8); b[19] = (byte) w;
        b[20] = (byte) (h >>> 24); b[21] = (byte) (h >>> 16); b[22] = (byte) (h >>> 8); b[23] = (byte) h;
        return b;
    }

    private static byte[] classWithStrings(String... constants) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "m/Sprites", null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_STATIC, "stitch", "()V", null, null);
        mv.visitCode();
        for (String c : constants) {
            mv.visitLdcInsn(c);
            mv.visitInsn(Opcodes.POP);
        }
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static JsonObject atlasOf(Map<String, byte[]> out) {
        byte[] a = out.get("assets/minecraft/atlases/blocks.json");
        return a == null ? null : JsonParser.parseString(new String(a, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void texturesOfModelsOutsideTheAtlasFoldersAreListed() {
        Map<String, byte[]> in = new LinkedHashMap<>();
        in.put("assets/m/models/block/machine.json", """
                {"parent":"block/cube","textures":{"side":"m:blocks/machine_side","top":"m:block/machine_top","particle":"#side","bottom":"stone"},
                 "loader":"forge:composite","children":{"core":{"textures":{"core":"m:machine/core"}}}}
                """.getBytes(StandardCharsets.UTF_8));
        in.put("assets/m/models/item/gem.json", "{\"parent\":\"item/generated\",\"textures\":{\"layer0\":\"m:items/gem\"}}".getBytes(StandardCharsets.UTF_8));
        in.put("assets/m/models/obj/pipe.mtl", "newmtl pipe\nmap_Kd m:pipes/pipe\n".getBytes(StandardCharsets.UTF_8));
        in.put("assets/m/textures/block/glass.png.mcmeta", "{\"ctm\":{\"textures\":[\"m:glass/glass_ctm\"]}}".getBytes(StandardCharsets.UTF_8));
        DataConverter1201.Stats stats = new DataConverter1201.Stats();
        Map<String, byte[]> out = Data1192.convertAll(in, List.of(), stats);
        same("""
                {"sources":[{"type":"single","resource":"m:blocks/machine_side"},{"type":"single","resource":"m:glass/glass_ctm"},
                 {"type":"single","resource":"m:items/gem"},{"type":"single","resource":"m:machine/core"},{"type":"single","resource":"m:pipes/pipe"},
                 {"type":"single","resource":"minecraft:stone"}]}
                """, atlasOf(out));
        assertEquals(1, stats.counts.get("1192_atlas"));
    }

    @Test
    void anAtlasFileOfTheJarIsExtendedNotReplaced() {
        Map<String, byte[]> in = new LinkedHashMap<>();
        in.put("assets/minecraft/atlases/blocks.json",
                "{\"sources\":[{\"type\":\"directory\",\"source\":\"glass\",\"prefix\":\"glass/\"},{\"type\":\"single\",\"resource\":\"m:items/gem\"}]}".getBytes(StandardCharsets.UTF_8));
        in.put("assets/m/models/item/gem.json", "{\"textures\":{\"layer0\":\"m:items/gem\",\"layer1\":\"m:items/gem_overlay\"}}".getBytes(StandardCharsets.UTF_8));
        Map<String, byte[]> out = Data1192.convertAll(in, List.of(), new DataConverter1201.Stats());
        same("""
                {"sources":[{"type":"directory","source":"glass","prefix":"glass/"},{"type":"single","resource":"m:items/gem"},
                 {"type":"single","resource":"m:items/gem_overlay"}]}
                """, atlasOf(out));
    }

    @Test
    void noAtlasFileWhenEverythingIsInTheAtlasFolders() {
        Map<String, byte[]> in = new LinkedHashMap<>();
        in.put("assets/m/models/block/a.json", "{\"textures\":{\"all\":\"m:block/a\",\"x\":\"minecraft:item/stick\",\"c\":\"entity/conduit/base\"}}".getBytes(StandardCharsets.UTF_8));
        assertNull(atlasOf(Data1192.convertAll(in, List.of(), new DataConverter1201.Stats())));
    }

    @Test
    void spritesTheCodeNamesAreListedWhenTheJarHasTheTexture() {
        Map<String, byte[]> in = new LinkedHashMap<>();
        in.put("assets/m/textures/fluid/oil_still.png", png(16, 512));      // an animation strip
        in.put("assets/m/textures/fluid/oil_flow.png", png(32, 32));
        in.put("assets/m/textures/gui/container.png", png(256, 256));       // a GUI sheet the code binds directly
        in.put("assets/m/textures/special/big_sheet.png", png(1024, 1024)); // too big to be a sprite
        in.put("assets/m/textures/block/ore.png", png(16, 16));             // in the atlas by directory already
        byte[] code = classWithStrings("m:fluid/oil_still", "fluid/oil_flow", "gui/container", "special/big_sheet", "m:block/ore",
                "textures/fluid/oil_still.png", "fluid/absent", "hello world");
        DataConverter1201.Stats stats = new DataConverter1201.Stats();
        Map<String, byte[]> out = Data1192.convertAll(in, List.of(code), stats);
        same("{\"sources\":[{\"type\":\"single\",\"resource\":\"m:fluid/oil_flow\"},{\"type\":\"single\",\"resource\":\"m:fluid/oil_still\"}]}", atlasOf(out));
        assertEquals(2, stats.counts.get("1192_atlas_code_sprites"));
        assertFalse(stats.counts.containsKey("1192_atlas_model_sprites"));
    }

    @Test
    void aTextureFolderOrFileNameStartTheCodeCompletesListsItsSprites() {
        Map<String, byte[]> in = new LinkedHashMap<>();
        in.put("assets/m/textures/part/cable/core/covered/red.png", png(16, 16));
        in.put("assets/m/textures/part/cable/core/covered/blue.png", png(16, 16));
        in.put("assets/m/textures/part/cable/core/covered/deep/x.png", png(16, 16)); // a subfolder: not directly in it
        in.put("assets/m/textures/part/cable/smart/channels_1.png", png(16, 16));
        in.put("assets/m/textures/part/cable/smart/channels_2.png", png(16, 16));
        in.put("assets/m/textures/part/cable/smart/other.png", png(16, 16));
        in.put("assets/m/textures/part/cable/glass/a.png", png(16, 16));
        in.put("assets/m/textures/part/sheet/big.png", png(1024, 1024));          // too big to be a sprite
        in.put("assets/m/textures/gui/widgets/w.png", png(16, 16));               // bound directly
        byte[] code = classWithStrings("part/cable/core/covered", "m:part/cable/smart/channels_", "part/sheet/", "gui/widgets/", "part/absent/");
        Map<String, byte[]> out = Data1192.convertAll(in, List.of(code, concat("part/cable/glass/\u0001")), new DataConverter1201.Stats());
        same("""
                {"sources":[{"type":"single","resource":"m:part/cable/core/covered/blue"},{"type":"single","resource":"m:part/cable/core/covered/red"},
                 {"type":"single","resource":"m:part/cable/glass/a"},{"type":"single","resource":"m:part/cable/smart/channels_1"},
                 {"type":"single","resource":"m:part/cable/smart/channels_2"}]}
                """, atlasOf(out));
    }

    /** A class whose one method concatenates with an invokedynamic recipe, as javac 9+ compiles {@code "a/" + x}. */
    private static byte[] concat(String recipe) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "m/Concat", null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_STATIC, "name", "(Ljava/lang/String;)Ljava/lang/String;", null, null);
        mv.visitCode();
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitInvokeDynamicInsn("makeConcatWithConstants", "(Ljava/lang/String;)Ljava/lang/String;",
                new org.objectweb.asm.Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/StringConcatFactory", "makeConcatWithConstants",
                        "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/invoke/CallSite;",
                        false),
                recipe);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    @Test
    void pngSizeReadsTheHeader() {
        int[] s = Data1192.pngSize(png(16, 48));
        assertEquals(16, s[0]);
        assertEquals(48, s[1]);
        assertNull(Data1192.pngSize("not a png at all, just text...".getBytes(StandardCharsets.UTF_8)));
    }
}
