package org.kylebeep.legacyconnector.loader.resource;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Forge's own blockstate format ({@code "forge_marker": 1}), which Forge 28 (1.14.4) still read and Forge 31 dropped: a mod's file becomes a vanilla one,
 * and each variant that changes its model (textures, submodels, a transform, an {@code .obj} file) a model file of its own. The rules are those of Forge's
 * {@code ForgeBlockStateV1}: {@code defaults} fill what a variant leaves open, a variant per property value is multiplied out over the properties (the first
 * property in alphabetical order wins; a full {@code "a=b,c=d"} variant wins over them). The {@code inventory} variant becomes the item's model when the mod
 * has no model file for the item, as Forge's item models fell back to it. A vanilla blockstate file that names an {@code .obj} file gets a model for it too.
 *
 * <p>The {@code custom} data of a model of a mod's own {@code ICustomModelLoader} (one without a file) goes into the made model file under {@link #CUSTOM};
 * the runtime's {@code ModelLoaderRegistry1144} hands it to the loader's model, as Forge did. Not carried: {@code gui3d}.
 */
public final class ForgeBlockstates1144 {
    private ForgeBlockstates1144() {}

    private static final Gson GSON = new Gson();
    /** Key of a made model file: the variant's {@code custom} data, each value as JSON text (what Forge's {@code process} got). Such a file's name starts with {@link #CUSTOM_FILE}. */
    static final String CUSTOM = "legacyconnector_custom";
    static final String CUSTOM_FILE = "custom_";
    /** States of one file beyond which it is left alone (a mistake in the file, or a block that never had a model per state). */
    private static final int MAX_STATES = 8192;
    private static final Set<String> CONTEXTS = Set.of("thirdperson_righthand", "thirdperson_lefthand", "firstperson_righthand", "firstperson_lefthand", "head",
            "gui", "ground", "fixed");
    private static final Set<String> TRANSFORM_KEYS = Set.of("translation", "rotation", "scale", "post-rotation", "matrix");
    /** Forge's named transforms ({@code forge:default-block} and so on) are vanilla's display settings of these models. */
    private static final Map<String, String> PRESETS = Map.of(
            "forge:default-block", "{\"gui\":{\"rotation\":[30,225,0],\"scale\":[0.625,0.625,0.625]},\"ground\":{\"translation\":[0,3,0],\"scale\":[0.25,0.25,0.25]},"
                    + "\"fixed\":{\"scale\":[0.5,0.5,0.5]},\"thirdperson_righthand\":{\"rotation\":[75,45,0],\"translation\":[0,2.5,0],\"scale\":[0.375,0.375,0.375]},"
                    + "\"firstperson_righthand\":{\"rotation\":[0,45,0],\"scale\":[0.4,0.4,0.4]},\"firstperson_lefthand\":{\"rotation\":[0,225,0],\"scale\":[0.4,0.4,0.4]}}",
            "forge:default-item", "{\"ground\":{\"translation\":[0,2,0],\"scale\":[0.5,0.5,0.5]},\"head\":{\"rotation\":[0,180,0],\"translation\":[0,13,7]},"
                    + "\"thirdperson_righthand\":{\"translation\":[0,3,1],\"scale\":[0.55,0.55,0.55]},\"firstperson_righthand\":{\"rotation\":[0,-90,25],"
                    + "\"translation\":[1.13,3.2,1.13],\"scale\":[0.68,0.68,0.68]},\"fixed\":{\"rotation\":[0,180,0]}}",
            "forge:default-tool", "{\"ground\":{\"translation\":[0,2,0],\"scale\":[0.5,0.5,0.5]},\"head\":{\"rotation\":[0,180,0],\"translation\":[0,13,7]},"
                    + "\"thirdperson_righthand\":{\"rotation\":[0,-90,55],\"translation\":[0,4,0.5],\"scale\":[0.85,0.85,0.85]},\"thirdperson_lefthand\":{"
                    + "\"rotation\":[0,90,-55],\"translation\":[0,4,0.5],\"scale\":[0.85,0.85,0.85]},\"firstperson_righthand\":{\"rotation\":[0,-90,25],"
                    + "\"translation\":[1.13,3.2,1.13],\"scale\":[0.68,0.68,0.68]},\"firstperson_lefthand\":{\"rotation\":[0,90,-25],"
                    + "\"translation\":[1.13,3.2,1.13],\"scale\":[0.68,0.68,0.68]},\"fixed\":{\"rotation\":[0,180,0]}}");

    /** The jar's resources with its Forge blockstates as vanilla ones, plus the models they need; a file that cannot be read stays as it is. */
    public static Map<String, byte[]> convertAll(Map<String, byte[]> entries, DataConverter1201.Stats stats) {
        Map<String, byte[]> out = new LinkedHashMap<>(entries);
        for (Map.Entry<String, byte[]> e : entries.entrySet()) {
            String path = e.getKey();
            int dir = path.indexOf("/blockstates/");
            if (dir < 0 || !path.startsWith("assets/") || !path.endsWith(".json") || path.indexOf('/', 7) != dir) continue;
            String text = new String(e.getValue(), StandardCharsets.UTF_8);
            if (!text.contains("forge_marker") && !text.contains(".obj\"")) continue;
            try {
                if (!(JsonParser.parseString(text) instanceof JsonObject file)) continue;
                File f = new File(path.substring(7, dir), path.substring(dir + 13, path.length() - 5), out);
                JsonObject vanilla = file.has("forge_marker") ? f.forge(file) : f.vanilla(file) ? file : null;
                if (vanilla == null) continue;
                out.put(path, bytes(vanilla));
                stats.add(file.has("forge_marker") ? "forge_blockstate_1144" : "obj_blockstate_1144");
            } catch (RuntimeException ex) {
                stats.add("unreadable_blockstate_1144");
            }
        }
        return out;
    }

    private static byte[] bytes(JsonObject o) {
        return GSON.toJson(o).getBytes(StandardCharsets.UTF_8);
    }

    /** One blockstate file being translated. */
    private static final class File {
        private final String namespace;
        private final String name;
        private final Map<String, byte[]> out;
        /** Model content to the location it was written under: variants that differ in rotation only share one. */
        private final Map<String, String> models = new LinkedHashMap<>();

        File(String namespace, String name, Map<String, byte[]> out) {
            this.namespace = namespace;
            this.name = name;
            this.out = out;
        }

        JsonObject forge(JsonObject file) {
            Map<String, List<JsonObject>> full = new LinkedHashMap<>();
            TreeMap<String, Map<String, JsonObject>> properties = new TreeMap<>();
            JsonObject variants = file.getAsJsonObject("variants");
            for (Map.Entry<String, JsonElement> e : variants.entrySet()) {
                String key = e.getKey();
                if (e.getValue() instanceof JsonArray list) {
                    for (JsonElement v : list) full.computeIfAbsent(key, k -> new ArrayList<>()).add(named(v.getAsJsonObject(), key));
                } else if (perValue(key, e.getValue().getAsJsonObject())) {
                    Map<String, JsonObject> values = properties.computeIfAbsent(key, k -> new LinkedHashMap<>());
                    for (Map.Entry<String, JsonElement> v : e.getValue().getAsJsonObject().entrySet()) {
                        values.put(v.getKey(), named(v.getValue().getAsJsonObject(), key + "=" + v.getKey()));
                    }
                } else {
                    full.computeIfAbsent(key, k -> new ArrayList<>()).add(named(e.getValue().getAsJsonObject(), key));
                }
            }
            long states = 1;
            for (Map<String, JsonObject> values : properties.values()) if ((states *= values.size()) > MAX_STATES) return null;
            Map<String, List<JsonObject>> resolved = new LinkedHashMap<>();
            if (!properties.isEmpty()) multiply(new ArrayList<>(properties.entrySet()), 0, "", new JsonObject(), resolved);
            for (Map.Entry<String, List<JsonObject>> e : full.entrySet()) {
                String key = sorted(e.getKey());
                List<JsonObject> base = resolved.get(key);
                List<JsonObject> own = new ArrayList<>();
                for (JsonObject v : e.getValue()) own.add(base == null || base.isEmpty() ? v : sync(v.deepCopy(), base.get(0)));
                resolved.put(key, own);
            }
            JsonObject defaults = file.get("defaults") instanceof JsonObject d ? d : new JsonObject();
            JsonObject vanilla = new JsonObject();
            for (Map.Entry<String, List<JsonObject>> e : resolved.entrySet()) {
                boolean state = e.getKey().isEmpty() || e.getKey().indexOf('=') > 0;
                if (!state && !e.getKey().equals("inventory")) continue;
                JsonArray list = new JsonArray();
                for (JsonObject v : e.getValue()) {
                    JsonObject variant = sync(v.deepCopy(), defaults);
                    if (state) {
                        JsonObject made = variant(variant);
                        if (made != null) list.add(made);
                    } else {
                        itemModel(variant);
                        break;
                    }
                }
                if (!list.isEmpty()) vanilla.add(e.getKey(), list.size() == 1 ? list.get(0) : list);
            }
            if (vanilla.isEmpty()) return null;
            JsonObject result = new JsonObject();
            result.add("variants", vanilla);
            return result;
        }

        /** A vanilla file: only its {@code .obj} models need a model file; true when there was one. */
        boolean vanilla(JsonObject file) {
            return objModels(file);
        }

        private boolean objModels(JsonElement at) {
            boolean changed = false;
            if (at instanceof JsonArray list) {
                for (JsonElement e : list) changed |= objModels(e);
            } else if (at instanceof JsonObject o) {
                if (o.get("model") instanceof JsonPrimitive p && p.getAsString().endsWith(".obj")) {
                    JsonObject model = new JsonObject();
                    obj(model, p.getAsString(), o);
                    o.addProperty("model", write(model));
                    return true;
                }
                for (Map.Entry<String, JsonElement> e : o.entrySet()) changed |= objModels(e.getValue());
            }
            return changed;
        }

        /** The blockstate entry of a complete variant, with the model file it needs; null for a variant without a model. */
        private JsonObject variant(JsonObject v) {
            if (!(v.get("model") instanceof JsonPrimitive) && !(v.get("submodel") instanceof JsonObject)) return null;
            JsonObject entry = new JsonObject();
            Map<String, JsonObject> parts = parts(v);
            boolean turned = false;
            for (JsonObject part : parts.values()) turned |= angle(part, "x") != angle(v, "x") || angle(part, "y") != angle(v, "y");
            JsonObject model = parts.isEmpty() ? model(v, false) : composite(v, parts, turned);
            entry.addProperty("model", model.size() == 1 && model.has("parent") ? model.get("parent").getAsString() : write(model));
            if (!turned) {
                if (angle(v, "x") != 0) entry.addProperty("x", angle(v, "x"));
                if (angle(v, "y") != 0) entry.addProperty("y", angle(v, "y"));
            }
            if (v.has("uvlock")) entry.add("uvlock", v.get("uvlock"));
            if (v.has("weight")) entry.add("weight", v.get("weight"));
            return entry;
        }

        private void itemModel(JsonObject v) {
            String file = "assets/" + namespace + "/models/item/" + name + ".json";
            if (out.containsKey(file) || !v.has("model")) return;
            Map<String, JsonObject> parts = parts(v);
            JsonObject model = parts.isEmpty() ? model(v, true) : composite(v, parts, true);
            JsonObject display = display(v.get("transform"));
            if (display != null) model.add("display", display);
            out.put(file, bytes(model));
        }

        /** The submodels of a variant: each takes the variant's textures and rotation where it has none of its own. */
        private static Map<String, JsonObject> parts(JsonObject v) {
            Map<String, JsonObject> parts = new LinkedHashMap<>();
            if (!(v.get("submodel") instanceof JsonObject submodels)) return parts;
            for (Map.Entry<String, JsonElement> e : submodels.entrySet()) {
                JsonElement value = e.getValue() instanceof JsonArray list && !list.isEmpty() ? list.get(0) : e.getValue();
                if (!(value instanceof JsonObject part)) continue;
                JsonObject whole = v.deepCopy();
                whole.remove("submodel");
                whole.remove("model");
                whole.remove("custom");
                whole = sync(part.deepCopy(), whole);
                if (whole.has("model")) parts.put(e.getKey(), whole);
            }
            return parts;
        }

        private JsonObject composite(JsonObject v, Map<String, JsonObject> parts, boolean turned) {
            JsonObject children = new JsonObject();
            if (v.has("model")) children.add("base", model(v, turned));
            for (Map.Entry<String, JsonObject> e : parts.entrySet()) {
                children.add(children.has(e.getKey()) ? "part_" + e.getKey() : e.getKey(), model(e.getValue(), turned));
            }
            JsonObject model = new JsonObject();
            // the particle and the display settings come from the base model
            if (v.get("model") instanceof JsonPrimitive p && !p.getAsString().endsWith(".obj")) model.add("parent", p);
            model.addProperty("loader", "forge:composite");
            if (v.get("textures") instanceof JsonObject t) model.add("textures", textures(t));
            model.add("children", children);
            return model;
        }

        /** The model of one variant or part; {@code turned}: with its rotation, which the blockstate entry then leaves out. */
        private JsonObject model(JsonObject v, boolean turned) {
            JsonObject model = new JsonObject();
            String location = v.get("model").getAsString();
            if (location.endsWith(".obj")) obj(model, location, v);
            else model.addProperty("parent", location);
            if (v.get("custom") instanceof JsonObject custom && !custom.isEmpty() && loaderModel(location)) {
                JsonObject data = new JsonObject();
                for (Map.Entry<String, JsonElement> e : custom.entrySet()) data.addProperty(e.getKey(), e.getValue().toString());
                model.add(CUSTOM, data);
            }
            if (v.get("textures") instanceof JsonObject t && !t.isEmpty()) model.add("textures", textures(t));
            if (v.get("smooth_lighting") instanceof JsonPrimitive p && !p.getAsBoolean()) model.addProperty("ambientocclusion", false);
            JsonObject transform = transform(v.get("transform"));
            int x = angle(v, "x"), y = angle(v, "y");
            if (transform == null && turned && (x != 0 || y != 0)) {
                transform = new JsonObject();
                JsonArray rotation = new JsonArray();
                if (y != 0) rotation.add(axis("y", -y));
                if (x != 0) rotation.add(axis("x", -x));
                transform.add("rotation", rotation);
                transform.addProperty("origin", "center");
            }
            if (transform != null) model.add("transform", transform);
            return model;
        }

        /** A model neither the jar nor Forge has a file or loader for: one of the mod's own model loader. */
        private boolean loaderModel(String location) {
            int colon = location.indexOf(':');
            String ns = colon < 0 ? "minecraft" : location.substring(0, colon);
            return !location.endsWith(".obj") && !ns.equals("minecraft") && !ns.equals("forge")
                    && !out.containsKey("assets/" + ns + "/models/" + location.substring(colon + 1) + ".json");
        }

        private void obj(JsonObject model, String location, JsonObject v) {
            int colon = location.indexOf(':');
            String ns = colon < 0 ? "minecraft" : location.substring(0, colon), path = location.substring(colon + 1);
            if (!path.startsWith("models/")) path = "models/" + path;
            model.addProperty("loader", "forge:obj");
            model.addProperty("model", ns + ":" + path);
            // Forge 28 never culled the faces of an .obj model against the neighbours
            model.addProperty("detectCullableFaces", false);
            if (v.get("custom") instanceof JsonObject custom && custom.has("flip-v")) {
                model.addProperty("flip-v", Boolean.parseBoolean(custom.get("flip-v").getAsString()));
            }
        }

        private String write(JsonObject model) {
            return models.computeIfAbsent(GSON.toJson(model), json -> {
                String path = "block/legacyconnector_states/" + (model.has(CUSTOM) ? CUSTOM_FILE : "") + name + "_" + models.size();
                out.put("assets/" + namespace + "/models/" + path + ".json", json.getBytes(StandardCharsets.UTF_8));
                return namespace + ":" + path;
            });
        }
    }

    // ---- variants

    /** Whether an entry of {@code variants} lists a property's values: Forge asks whether its first member is an object. */
    private static boolean perValue(String key, JsonObject o) {
        if (key.isEmpty() || key.indexOf('=') >= 0 || o.isEmpty()) return false;
        Collection<JsonElement> values = o.asMap().values();
        for (JsonElement v : values) if (!(v instanceof JsonObject)) return false;
        return true;
    }

    /** A variant with its simple submodel ({@code "submodel": "mod:block/x"}) under the variant's own name, as Forge names it. */
    private static JsonObject named(JsonObject v, String key) {
        if (!(v.get("submodel") instanceof JsonObject) && !(v.get("submodel") instanceof JsonPrimitive)) return v;
        JsonObject copy = v.deepCopy(), submodels = new JsonObject();
        if (v.get("submodel") instanceof JsonPrimitive p) {
            JsonObject part = new JsonObject();
            part.add("model", p);
            for (String own : List.of("x", "y", "transform", "textures", "uvlock")) if (v.has(own)) part.add(own, v.get(own));
            submodels.add(key, part);
            // what the variant says is about its submodel, not about the model it is added to
            for (String own : List.of("x", "y", "transform")) if (!v.has("model")) copy.remove(own);
        } else {
            for (Map.Entry<String, JsonElement> e : v.getAsJsonObject("submodel").entrySet()) {
                JsonElement part = e.getValue();
                if (part instanceof JsonPrimitive p) {
                    JsonObject o = new JsonObject();
                    o.add("model", p);
                    part = o;
                }
                submodels.add(e.getKey(), part);
            }
        }
        copy.add("submodel", submodels);
        return copy;
    }

    private static void multiply(List<Map.Entry<String, Map<String, JsonObject>>> properties, int at, String key, JsonObject variant,
            Map<String, List<JsonObject>> out) {
        if (at == properties.size()) {
            out.put(key, new ArrayList<>(List.of(variant)));
            return;
        }
        for (Map.Entry<String, JsonObject> value : properties.get(at).getValue().entrySet()) {
            multiply(properties, at + 1, key + (at == 0 ? "" : ",") + properties.get(at).getKey() + "=" + value.getKey(), sync(variant.deepCopy(), value.getValue()), out);
        }
    }

    private static String sorted(String key) {
        if (key.indexOf(',') < 0) return key;
        String[] parts = key.split(",");
        java.util.Arrays.sort(parts);
        return String.join(",", parts);
    }

    /** Fills what {@code v} leaves open from {@code from}; rotation and transform are one setting. */
    private static JsonObject sync(JsonObject v, JsonObject from) {
        boolean placed = v.has("x") || v.has("y") || v.has("transform");
        for (Map.Entry<String, JsonElement> e : from.entrySet()) {
            String key = e.getKey();
            switch (key) {
                case "x", "y", "transform" -> {
                    if (!placed) v.add(key, e.getValue());
                }
                case "textures", "custom", "submodel" -> {
                    if (!(v.get(key) instanceof JsonObject own)) {
                        if (!v.has(key)) v.add(key, e.getValue().deepCopy());
                    } else if (e.getValue() instanceof JsonObject more) {
                        for (Map.Entry<String, JsonElement> m : more.entrySet()) if (!own.has(m.getKey())) own.add(m.getKey(), m.getValue());
                    }
                }
                default -> {
                    if (!v.has(key)) v.add(key, e.getValue());
                }
            }
        }
        return v;
    }

    private static int angle(JsonObject v, String axis) {
        return v.get(axis) instanceof JsonPrimitive p && p.isNumber() ? Math.floorMod(p.getAsInt(), 360) : 0;
    }

    private static JsonObject axis(String axis, int degrees) {
        JsonObject o = new JsonObject();
        o.addProperty(axis, degrees);
        return o;
    }

    /** The textures a model file can hold: Forge's empty name took a texture away, which has no counterpart. */
    private static JsonObject textures(JsonObject from) {
        JsonObject out = new JsonObject();
        for (Map.Entry<String, JsonElement> e : from.entrySet()) {
            if (e.getValue() instanceof JsonPrimitive p && !p.getAsString().isEmpty()) out.add(e.getKey(), p);
        }
        return out;
    }

    // ---- transforms

    /** The transform of the whole model (Forge applied it about the block's centre); null for none, or one per perspective only. */
    private static JsonObject transform(JsonElement transform) {
        if (!(transform instanceof JsonObject t)) return null;
        JsonObject out = new JsonObject();
        for (Map.Entry<String, JsonElement> e : t.entrySet()) if (TRANSFORM_KEYS.contains(e.getKey())) out.add(e.getKey(), e.getValue());
        if (out.isEmpty()) return null;
        if (!out.has("matrix")) out.addProperty("origin", "center");
        return out;
    }

    /** The per-perspective transforms of an item as a model file's display settings (translations in sixteenths of a block); null for none. */
    private static JsonObject display(JsonElement transform) {
        if (transform instanceof JsonPrimitive p) {
            String preset = PRESETS.get(p.getAsString());
            return preset == null ? null : JsonParser.parseString(preset).getAsJsonObject();
        }
        if (!(transform instanceof JsonObject t)) return null;
        JsonObject display = new JsonObject();
        for (Map.Entry<String, JsonElement> e : t.entrySet()) {
            String context = e.getKey().equals("thirdperson") || e.getKey().equals("firstperson") ? e.getKey() + "_righthand" : e.getKey();
            if (!CONTEXTS.contains(context) || !(e.getValue() instanceof JsonObject from)) continue;
            JsonObject to = new JsonObject();
            JsonArray rotation = euler(from.get("rotation"));
            if (rotation != null) to.add("rotation", rotation);
            if (from.get("translation") instanceof JsonArray a && a.size() == 3) {
                JsonArray moved = new JsonArray();
                for (JsonElement c : a) moved.add(c.getAsFloat() * 16.0F);
                to.add("translation", moved);
            }
            if (from.get("scale") instanceof JsonArray a) {
                to.add("scale", a);
            } else if (from.get("scale") instanceof JsonPrimitive p) {
                JsonArray scale = new JsonArray();
                for (int i = 0; i < 3; i++) scale.add(p);
                to.add("scale", scale);
            }
            display.add(context, to);
        }
        return display.isEmpty() ? null : display;
    }

    /** {@code {"x": 90}} or a list of those as x, y, z angles, which display settings apply in that order; null when the list has another order. */
    private static JsonArray euler(JsonElement rotation) {
        float[] angles = new float[3];
        int last = -1;
        List<JsonElement> turns = rotation instanceof JsonArray a ? a.asList() : rotation == null ? List.of() : List.of(rotation);
        for (JsonElement e : turns) {
            if (!(e instanceof JsonObject o) || o.size() != 1) return null;
            Map.Entry<String, JsonElement> turn = o.entrySet().iterator().next();
            float degrees = turn.getValue().getAsFloat();
            int axis = "xyz".indexOf(turn.getKey());
            if (axis < 0) return null;
            if (degrees == 0.0F) continue;
            if (axis <= last) return null;
            angles[last = axis] = degrees;
        }
        if (last < 0) return null;
        JsonArray out = new JsonArray();
        for (float angle : angles) out.add(angle);
        return out;
    }
}
