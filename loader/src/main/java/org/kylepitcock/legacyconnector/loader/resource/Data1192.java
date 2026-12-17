package org.kylepitcock.legacyconnector.loader.resource;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonReader;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Forward stage C, data side: the data and resource packs of a Forge 1.19.2 jar (pack formats 8 to 10) brought to what Forge 1.20.1 read (format 15), so
 * that {@link DataConverter1201} then takes them on to NeoForge 1.21.1 as it does for real 1.20.1 jars. Runs before it, for 1.19.2 jars only; every rule
 * is a format change of Minecraft 1.19.3 to 1.20.1, never a rule about one mod. Pure functions of the entries (plus the jar's class constants for the
 * atlas listing), so it can be unit tested file by file.
 *
 * <ul>
 *   <li><b>Smithing</b> (1.19.4/1.20): {@code minecraft:smithing} (base + addition) became {@code minecraft:smithing_transform}, which also has a template
 *   slot. The converted recipe gets an empty template: the smithing table then crafts it with the template slot left empty, exactly the 1.19.2 recipe
 *   (an empty ingredient matches the empty slot). Costing a netherite upgrade template, as vanilla's own netherite recipes do since 1.20, would change the
 *   mod's balance. Recipe viewers list a recipe with an empty ingredient as incomplete and may hide it.</li>
 *   <li><b>{@code alternative}</b> loot condition (1.20): renamed {@code minecraft:any_of}, same {@code terms}.</li>
 *   <li><b>Biomes</b> (1.19.4): {@code "precipitation": "none|rain|snow"} became {@code "has_precipitation": bool} (rain or snow follows the temperature).
 *   One unreadable biome fails the whole world-generation registry load.</li>
 *   <li><b>Advancements</b> (1.20): {@code placed_block}, {@code item_used_on_block} and {@code allay_drop_item_on_block} read their block, state,
 *   location and item through one list of loot conditions ({@code "location": [...]}).</li>
 *   <li><b>Vanilla tags removed in 1.20</b>: {@code minecraft:replaceable_plants} is {@code minecraft:replaceable_by_trees} (references and a mod's additions
 *   to the vanilla tag).</li>
 *   <li><b>Fonts</b> (1.20): the {@code legacy_unicode} provider is gone; vanilla's unicode pages are the {@code minecraft:include/unifont} reference.</li>
 *   <li><b>Atlases</b> (1.19.3): the block atlas holds only what {@code atlases/blocks.json} lists ({@code block/}, {@code item/}...); 1.19.2 stitched every
 *   texture a model named and every sprite the code added in {@code TextureStitchEvent.Pre}. The jar gets {@code assets/minecraft/atlases/blocks.json}
 *   with a {@code single} source per such texture (each mod is a pack of its own, so the files of all mods stack).</li>
 * </ul>
 */
public final class Data1192 {
    private Data1192() {
    }

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();

    /** Vanilla tags 1.20 removed under a successor that holds the same kind of blocks. */
    static final Map<String, String> RENAMED_TAGS = Map.of("minecraft:replaceable_plants", "minecraft:replaceable_by_trees");
    /** The folders the 1.20.1 / 1.21.1 block atlas takes by directory (vanilla {@code atlases/blocks.json}). */
    private static final List<String> BLOCK_ATLAS_DIRS = List.of("block/", "item/", "entity/conduit/");
    /**
     * Texture folders a code constant can name without meaning a block-atlas sprite: textures bound directly (GUI, entity, armor models, environment...)
     * or stitched into another atlas by a vanilla directory source (particles, paintings, mob effects, chests, signs, beds...).
     */
    private static final List<String> NOT_BLOCK_SPRITE_DIRS = List.of("block/", "item/", "entity/", "gui/", "models/", "model/", "particle/", "particles/",
            "mob_effect/", "painting/", "environment/", "misc/", "font/", "map/", "colormap/", "effect/", "trims/", "atlas/", "armor/", "shaders/", "sky/");
    private static final Set<String> LOCATION_TRIGGERS = Set.of("minecraft:placed_block", "minecraft:item_used_on_block", "minecraft:allay_drop_item_on_block");
    /** Largest side of a texture named only by code that is still listed: a sprite, not a GUI sheet or a skin (an animation strip may be taller). */
    private static final int MAX_CODE_SPRITE = 256;

    // ---- whole jar --------------------------------------------------------------------------------------------------------------

    /**
     * Converts a 1.19.2 jar's resources (all entries; other entries are kept as they are). {@code classes} are the jar's class files, read only for the
     * sprites its code names (may be empty).
     */
    public static Map<String, byte[]> convertAll(Map<String, byte[]> entries, Iterable<byte[]> classes, DataConverter1201.Stats stats) {
        Map<String, byte[]> out = new LinkedHashMap<>();
        for (var e : entries.entrySet()) {
            String name = e.getKey();
            byte[] data = e.getValue();
            String np = mapPath(name);
            byte[] converted;
            try {
                converted = convert(name, data, stats);
            } catch (RuntimeException ex) {
                stats.add("1192_convert_failed");
                converted = data;
            }
            if (!np.equals(name)) stats.add("1192_tag_renamed");
            byte[] previous = out.get(np);
            out.put(np, previous != null && np.contains("/tags/") ? mergeTagValues(previous, converted) : converted);
        }
        atlas(out, classes, stats);
        return out;
    }

    /** The 1.20.1 path of an entry: a mod's additions to a vanilla tag that 1.20 renamed move to the successor; everything else keeps its path. */
    public static String mapPath(String path) {
        for (var r : RENAMED_TAGS.entrySet()) {
            String from = r.getKey().substring("minecraft:".length());
            String to = r.getValue().substring("minecraft:".length());
            for (String kind : new String[] {"blocks", "items"}) {
                if (path.equals("data/minecraft/tags/" + kind + "/" + from + ".json")) return "data/minecraft/tags/" + kind + "/" + to + ".json";
            }
        }
        return path;
    }

    /** One entry in its 1.20.1 form; entries this stage does not touch are returned as the same array. */
    public static byte[] convert(String path, byte[] data, DataConverter1201.Stats stats) {
        if (!path.endsWith(".json")) return data;
        boolean isData = path.startsWith("data/");
        boolean isFont = path.startsWith("assets/") && path.contains("/font/");
        if (!isData && !isFont) return data;
        JsonElement root = parse(data);
        if (root == null) return data;
        Set<String> hits = new LinkedHashSet<>();
        if (isFont) {
            if (root.isJsonObject()) font(root.getAsJsonObject(), hits);
        } else {
            String[] p = path.split("/", 4);
            String dir = p.length > 2 ? p[2] : "";
            if (dir.equals("recipes")) smithing(root, hits);
            if (dir.equals("advancements") && root.isJsonObject()) advancement(root.getAsJsonObject(), hits);
            if (path.contains("/worldgen/biome/") && !path.contains("/tags/") && root.isJsonObject()) biome(root.getAsJsonObject(), hits);
            lootConditions(root, hits);
            renamedTags(root, hits);
        }
        if (hits.isEmpty()) return data;
        for (String h : hits) stats.add(h);
        return GSON.toJson(root).getBytes(StandardCharsets.UTF_8);
    }

    private static JsonElement parse(byte[] data) {
        try {
            String text = new String(data, StandardCharsets.UTF_8);
            if (text.startsWith("﻿")) text = text.substring(1);
            JsonReader reader = new JsonReader(new StringReader(text));
            reader.setLenient(true);
            JsonElement e = JsonParser.parseReader(reader);
            return e != null && (e.isJsonObject() || e.isJsonArray()) ? e : null;
        } catch (RuntimeException e) {
            return null; // DataConverter1201 counts unparsable files
        }
    }

    // ---- recipes -------------------------------------------------------------------------------------------------------------------

    /** {@code minecraft:smithing} anywhere in a recipe file (also inside Forge's conditional recipes and mods' wrapper recipes). */
    static void smithing(JsonElement e, Set<String> hits) {
        if (e.isJsonArray()) {
            for (JsonElement x : e.getAsJsonArray()) smithing(x, hits);
            return;
        }
        if (!e.isJsonObject()) return;
        JsonObject o = e.getAsJsonObject();
        if (isString(o.get("type")) && (o.get("type").getAsString().equals("minecraft:smithing") || o.get("type").getAsString().equals("smithing"))
                && o.has("base") && o.has("addition")) {
            JsonObject r = new JsonObject();
            r.addProperty("type", "minecraft:smithing_transform");
            r.add("template", o.has("template") ? o.get("template") : new JsonArray());
            for (var en : o.entrySet()) if (!en.getKey().equals("type") && !en.getKey().equals("template")) r.add(en.getKey(), en.getValue());
            for (String k : new ArrayList<>(o.keySet())) o.remove(k);
            for (var en : r.entrySet()) o.add(en.getKey(), en.getValue());
            hits.add("1192_smithing");
        }
        for (JsonElement v : new ArrayList<>(o.asMap().values())) smithing(v, hits);
    }

    // ---- loot conditions -------------------------------------------------------------------------------------------------------

    /** {@code minecraft:alternative} is {@code minecraft:any_of} since 1.20 (loot tables, predicates, modifiers, advancements: any data file). */
    static void lootConditions(JsonElement e, Set<String> hits) {
        if (e.isJsonArray()) {
            for (JsonElement x : e.getAsJsonArray()) lootConditions(x, hits);
            return;
        }
        if (!e.isJsonObject()) return;
        JsonObject o = e.getAsJsonObject();
        JsonElement c = o.get("condition");
        if (isString(c) && (c.getAsString().equals("minecraft:alternative") || c.getAsString().equals("alternative"))) {
            o.addProperty("condition", "minecraft:any_of");
            hits.add("1192_alternative_condition");
        }
        for (JsonElement v : o.asMap().values()) lootConditions(v, hits);
    }

    // ---- biomes ------------------------------------------------------------------------------------------------------------------

    static void biome(JsonObject o, Set<String> hits) {
        if (!o.has("precipitation") || o.has("has_precipitation")) return;
        JsonElement p = o.remove("precipitation");
        o.addProperty("has_precipitation", !(isString(p) && p.getAsString().equals("none")));
        hits.add("1192_biome_precipitation");
    }

    // ---- advancements --------------------------------------------------------------------------------------------------------------

    /**
     * 1.19.2 {@code placed_block} conditions: {@code block}, {@code state}, {@code location} (a location predicate), {@code item} (an item predicate);
     * {@code item_used_on_block} / {@code allay_drop_item_on_block}: {@code location}, {@code item}. 1.20 reads one {@code location} list of loot conditions
     * in the block-location context: the block and its state as {@code block_state_property}, the place as {@code location_check}, the item as
     * {@code match_tool}.
     */
    static void advancement(JsonObject adv, Set<String> hits) {
        if (adv.has("advancements") && adv.get("advancements").isJsonArray()) { // Forge's conditional advancement
            for (JsonElement b : adv.getAsJsonArray("advancements")) {
                if (b.isJsonObject() && b.getAsJsonObject().has("advancement") && b.getAsJsonObject().get("advancement").isJsonObject()) {
                    advancement(b.getAsJsonObject().getAsJsonObject("advancement"), hits);
                }
            }
        }
        if (!adv.has("criteria") || !adv.get("criteria").isJsonObject()) return;
        for (JsonElement crit : adv.getAsJsonObject("criteria").asMap().values()) {
            if (!crit.isJsonObject()) continue;
            JsonObject c = crit.getAsJsonObject();
            if (!isString(c.get("trigger")) || !LOCATION_TRIGGERS.contains(c.get("trigger").getAsString())) continue;
            if (!c.has("conditions") || !c.get("conditions").isJsonObject()) continue;
            JsonObject cond = c.getAsJsonObject("conditions");
            if (locationTrigger(cond)) hits.add("1192_advancement_location");
        }
    }

    static boolean locationTrigger(JsonObject cond) {
        JsonElement location = cond.get("location");
        boolean old = cond.has("block") || cond.has("state") || cond.has("item") || location != null && location.isJsonObject();
        if (!old) return false;
        JsonArray list = new JsonArray();
        JsonElement block = cond.remove("block");
        JsonElement state = cond.remove("state");
        if (block != null && isString(block)) {
            JsonObject b = new JsonObject();
            b.addProperty("condition", "minecraft:block_state_property");
            b.add("block", block);
            if (state != null && state.isJsonObject()) b.add("properties", state);
            list.add(b);
        } else if (state != null && state.isJsonObject()) {
            JsonObject blockPredicate = new JsonObject();
            blockPredicate.add("state", state);
            JsonObject predicate = new JsonObject();
            predicate.add("block", blockPredicate);
            JsonObject l = new JsonObject();
            l.addProperty("condition", "minecraft:location_check");
            l.add("predicate", predicate);
            list.add(l);
        }
        if (location != null && location.isJsonObject()) {
            cond.remove("location");
            if (!location.getAsJsonObject().isEmpty()) {
                JsonObject l = new JsonObject();
                l.addProperty("condition", "minecraft:location_check");
                l.add("predicate", location);
                list.add(l);
            }
        } else if (location != null && location.isJsonArray()) {
            cond.remove("location");
            list.addAll(location.getAsJsonArray());
        }
        JsonElement item = cond.remove("item");
        if (item != null && item.isJsonObject() && !item.getAsJsonObject().isEmpty()) {
            JsonObject t = new JsonObject();
            t.addProperty("condition", "minecraft:match_tool");
            t.add("predicate", item);
            list.add(t);
        }
        if (!list.isEmpty()) cond.add("location", list);
        return true;
    }

    // ---- tags ------------------------------------------------------------------------------------------------------------------------

    /** References to a renamed vanilla tag: {@code "#minecraft:replaceable_plants"} in tag lists, {@code "minecraft:replaceable_plants"} as a tag field. */
    static void renamedTags(JsonElement e, Set<String> hits) {
        if (e.isJsonArray()) {
            JsonArray a = e.getAsJsonArray();
            for (int i = 0; i < a.size(); i++) {
                String r = renamedTag(a.get(i));
                if (r != null) {
                    a.set(i, new JsonPrimitive(r));
                    hits.add("1192_tag_reference");
                } else {
                    renamedTags(a.get(i), hits);
                }
            }
            return;
        }
        if (!e.isJsonObject()) return;
        JsonObject o = e.getAsJsonObject();
        for (String k : new ArrayList<>(o.keySet())) {
            String r = renamedTag(o.get(k));
            if (r != null) {
                o.addProperty(k, r);
                hits.add("1192_tag_reference");
            } else {
                renamedTags(o.get(k), hits);
            }
        }
    }

    private static String renamedTag(JsonElement v) {
        if (!isString(v)) return null;
        String s = v.getAsString();
        boolean hash = s.startsWith("#");
        String to = RENAMED_TAGS.get(hash ? s.substring(1) : s);
        return to == null ? null : (hash ? "#" : "") + to;
    }

    private static byte[] mergeTagValues(byte[] a, byte[] b) {
        JsonElement x = parse(a);
        JsonElement y = parse(b);
        if (x == null || y == null || !x.isJsonObject() || !y.isJsonObject()) return b;
        JsonObject xo = x.getAsJsonObject();
        JsonArray values = xo.has("values") && xo.get("values").isJsonArray() ? xo.getAsJsonArray("values") : new JsonArray();
        JsonObject yo = y.getAsJsonObject();
        if (yo.has("values") && yo.get("values").isJsonArray()) {
            for (JsonElement v : yo.getAsJsonArray("values")) if (!values.contains(v)) values.add(v);
        }
        xo.add("values", values);
        if (isTrue(yo.get("replace"))) xo.addProperty("replace", true);
        return GSON.toJson(xo).getBytes(StandardCharsets.UTF_8);
    }

    // ---- fonts -----------------------------------------------------------------------------------------------------------------------

    /** {@code legacy_unicode} (removed in 1.20): vanilla's pages become the {@code include/unifont} reference, a mod's own pages cannot be read and go. */
    static void font(JsonObject o, Set<String> hits) {
        if (!o.has("providers") || !o.get("providers").isJsonArray()) return;
        JsonArray providers = o.getAsJsonArray("providers");
        JsonArray out = new JsonArray();
        boolean changed = false;
        for (JsonElement p : providers) {
            if (p.isJsonObject() && isString(p.getAsJsonObject().get("type"))
                    && p.getAsJsonObject().get("type").getAsString().replace("minecraft:", "").equals("legacy_unicode")) {
                changed = true;
                JsonElement template = p.getAsJsonObject().get("template");
                if (template == null || isString(template) && template.getAsString().replace("minecraft:", "").equals("font/unicode_page_%s.png")) {
                    JsonObject ref = new JsonObject();
                    ref.addProperty("type", "reference");
                    ref.addProperty("id", "minecraft:include/unifont");
                    out.add(ref);
                }
                continue;
            }
            out.add(p);
        }
        if (!changed) return;
        o.add("providers", out);
        hits.add("1192_font_legacy_unicode");
    }

    // ---- block atlas -----------------------------------------------------------------------------------------------------------

    /**
     * Adds a {@code single} source to the jar's {@code assets/minecraft/atlases/blocks.json} for every texture its models (and OBJ material files, and
     * texture metadata naming more sprites) use outside the folders the block atlas takes by directory, and for every sprite its code names by string
     * (the {@code TextureStitchEvent.Pre} additions: a texture of the jar in a folder of its own, small enough to be a sprite).
     */
    static void atlas(Map<String, byte[]> out, Iterable<byte[]> classes, DataConverter1201.Stats stats) {
        Set<String> sprites = new TreeSet<>();
        Set<String> namespaces = new TreeSet<>();
        for (var e : out.entrySet()) {
            String n = e.getKey();
            if (!n.startsWith("assets/")) continue;
            int slash = n.indexOf('/', 7);
            if (slash < 0) continue;
            String ns = n.substring(7, slash);
            namespaces.add(ns);
            String rest = n.substring(slash + 1);
            if (rest.startsWith("models/") && n.endsWith(".json")) {
                JsonElement model = parse(e.getValue());
                if (model != null) modelTextures(model, sprites);
            } else if (rest.startsWith("models/") && n.endsWith(".mtl")) {
                for (String line : new String(e.getValue(), StandardCharsets.UTF_8).split("\\R")) {
                    String t = line.strip();
                    if (!t.startsWith("map_")) continue;
                    String[] parts = t.split("\\s+");
                    if (parts.length >= 2) addSprite(parts[parts.length - 1], sprites);
                }
            } else if (rest.startsWith("textures/") && n.endsWith(".png.mcmeta")) {
                JsonElement meta = parse(e.getValue());
                if (meta != null) metadataTextures(meta, sprites);
            }
        }
        int fromModels = sprites.size();
        if (classes != null) {
            for (String s : codeStrings(classes)) {
                String key = codeSprite(s, namespaces, out);
                if (key != null) sprites.add(key);
            }
        }
        int fromCode = sprites.size() - fromModels;
        if (sprites.isEmpty()) return;
        String path = "assets/minecraft/atlases/blocks.json";
        JsonObject atlas = null;
        if (out.containsKey(path)) {
            JsonElement existing = parse(out.get(path));
            if (existing != null && existing.isJsonObject()) atlas = existing.getAsJsonObject();
        }
        if (atlas == null) atlas = new JsonObject();
        JsonArray sources = atlas.has("sources") && atlas.get("sources").isJsonArray() ? atlas.getAsJsonArray("sources") : new JsonArray();
        Set<String> listed = new LinkedHashSet<>();
        for (JsonElement s : sources) {
            if (s.isJsonObject() && isString(s.getAsJsonObject().get("resource"))) listed.add(withNamespace(s.getAsJsonObject().get("resource").getAsString()));
        }
        int added = 0;
        for (String sprite : sprites) {
            if (!listed.add(sprite)) continue;
            JsonObject single = new JsonObject();
            single.addProperty("type", "single");
            single.addProperty("resource", sprite);
            sources.add(single);
            added++;
        }
        if (added == 0) return;
        atlas.add("sources", sources);
        out.put(path, GSON.toJson(atlas).getBytes(StandardCharsets.UTF_8));
        stats.add("1192_atlas");
        if (fromModels > 0) stats.counts.merge("1192_atlas_model_sprites", fromModels, Integer::sum);
        if (fromCode > 0) stats.counts.merge("1192_atlas_code_sprites", fromCode, Integer::sum);
    }

    /** The {@code textures} maps anywhere in a model (Forge's composite, separate-transforms and loader models nest whole models). */
    static void modelTextures(JsonElement e, Set<String> sprites) {
        if (e.isJsonArray()) {
            for (JsonElement x : e.getAsJsonArray()) modelTextures(x, sprites);
            return;
        }
        if (!e.isJsonObject()) return;
        for (var en : e.getAsJsonObject().entrySet()) {
            if (en.getKey().equals("textures") && en.getValue().isJsonObject()) {
                for (JsonElement t : en.getValue().getAsJsonObject().asMap().values()) if (isString(t)) addSprite(t.getAsString(), sprites);
            } else {
                modelTextures(en.getValue(), sprites);
            }
        }
    }

    /** A texture's {@code .mcmeta} naming further sprites of the same block (connected-texture metadata): its {@code textures} lists. */
    static void metadataTextures(JsonElement e, Set<String> sprites) {
        if (e.isJsonArray()) {
            for (JsonElement x : e.getAsJsonArray()) metadataTextures(x, sprites);
            return;
        }
        if (!e.isJsonObject()) return;
        for (var en : e.getAsJsonObject().entrySet()) {
            if (en.getKey().equals("textures") && en.getValue().isJsonArray()) {
                for (JsonElement t : en.getValue().getAsJsonArray()) if (isString(t)) addSprite(t.getAsString(), sprites);
            } else {
                metadataTextures(en.getValue(), sprites);
            }
        }
    }

    /** Adds a model texture reference ({@code ns:path} or {@code path}) unless it is a variable, malformed or already in the atlas by directory. */
    static void addSprite(String ref, Set<String> sprites) {
        if (ref.isEmpty() || ref.startsWith("#") || ref.endsWith(".png") || ref.indexOf(' ') >= 0) return;
        String full = withNamespace(ref);
        int colon = full.indexOf(':');
        String ns = full.substring(0, colon);
        String path = full.substring(colon + 1);
        if (path.isEmpty() || !ns.matches("[a-z0-9_.-]+") || !path.matches("[a-z0-9/._-]+")) return;
        for (String dir : BLOCK_ATLAS_DIRS) if (path.startsWith(dir)) return;
        if (ns.equals("minecraft") && path.equals("missingno")) return;
        sprites.add(full);
    }

    private static String withNamespace(String ref) {
        return ref.indexOf(':') < 0 ? "minecraft:" + ref : ref;
    }

    /** A string constant of the code that names a texture of the jar as a sprite ({@code "ns:fluid/oil_still"}, {@code "fluid/oil_still"}), or null. */
    static String codeSprite(String s, Set<String> namespaces, Map<String, byte[]> entries) {
        if (s.isEmpty() || s.length() > 200 || s.contains(".png") || s.contains("textures/") || s.startsWith("#")) return null;
        int colon = s.indexOf(':');
        String path = colon < 0 ? s : s.substring(colon + 1);
        if (!path.matches("[a-z0-9_.-]+(/[a-z0-9_.-]+)+")) return null;
        for (String dir : NOT_BLOCK_SPRITE_DIRS) if (path.startsWith(dir)) return null;
        Iterable<String> candidates = colon < 0 ? namespaces : List.of(s.substring(0, colon));
        for (String ns : candidates) {
            byte[] png = entries.get("assets/" + ns + "/textures/" + path + ".png");
            if (png == null) continue;
            int[] size = pngSize(png);
            if (size == null || size[0] > MAX_CODE_SPRITE || size[0] == 0) return null;
            if (size[1] > MAX_CODE_SPRITE && size[1] % size[0] != 0) return null; // taller than a sprite and not an animation strip
            return ns + ":" + path;
        }
        return null;
    }

    /** Width and height from a PNG's header, or null when it is not one. */
    static int[] pngSize(byte[] png) {
        if (png.length < 24 || (png[0] & 0xFF) != 0x89 || png[1] != 'P' || png[2] != 'N' || png[3] != 'G') return null;
        if (png[12] != 'I' || png[13] != 'H' || png[14] != 'D' || png[15] != 'R') return null;
        int w = ((png[16] & 0xFF) << 24) | ((png[17] & 0xFF) << 16) | ((png[18] & 0xFF) << 8) | (png[19] & 0xFF);
        int h = ((png[20] & 0xFF) << 24) | ((png[21] & 0xFF) << 16) | ((png[22] & 0xFF) << 8) | (png[23] & 0xFF);
        return new int[] {w, h};
    }

    /** The string constants of the classes ({@code ldc} and constant field values). */
    static Set<String> codeStrings(Iterable<byte[]> classes) {
        Set<String> out = new LinkedHashSet<>();
        for (byte[] bytes : classes) {
            try {
                new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
                    @Override
                    public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
                        if (value instanceof String s) out.add(s);
                        return null;
                    }

                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                        return new MethodVisitor(Opcodes.ASM9) {
                            @Override
                            public void visitLdcInsn(Object value) {
                                if (value instanceof String s) out.add(s);
                            }
                        };
                    }
                }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            } catch (RuntimeException e) {
                // a class ASM cannot read gives no constants
            }
        }
        return out;
    }

    // ---- helpers ---------------------------------------------------------------------------------------------------------------

    private static boolean isString(JsonElement e) {
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isString();
    }

    private static boolean isTrue(JsonElement e) {
        return e != null && e.isJsonPrimitive() && (e.getAsJsonPrimitive().isBoolean() ? e.getAsBoolean() : "true".equals(e.getAsString()));
    }
}
