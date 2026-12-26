package org.kylebeep.legacyconnector.loader.resource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Data in the 1.20.1 form of a mod whose native 1.21.1 build is installed: its add-ons' recipes, loot tables and registry files name its item tag keys and
 * write its loot functions as the 1.20.1 build read them. The rows are in {@code legacyconnector/compat/mod-data-1201.tsv}; the shapes every mod shares
 * (Forge's fluid stacks, item stacks, attribute operations) need none.
 */
final class ModData1201 {
    private ModData1201() {}

    static final String RESOURCE = "/legacyconnector/compat/mod-data-1201.tsv";

    private record Row(String mod, String target, String form) {}

    private static final Map<String, Row> ITEM = new HashMap<>(), LOOT = new HashMap<>(), INGREDIENT = new HashMap<>();
    private static final Map<String, List<Row>> RECIPE = new HashMap<>();
    private static final Map<String, String> OPERATIONS = Map.of("ADDITION", "add_value", "MULTIPLY_BASE", "add_multiplied_base", "MULTIPLY_TOTAL", "add_multiplied_total");

    static {
        try (InputStream in = ModData1201.class.getResourceAsStream(RESOURCE);
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] c = line.split("\t");
                if (c.length != 5) throw new IllegalStateException(RESOURCE + ": " + line);
                Row row = new Row(c[1], c[3], c[4]);
                switch (c[0]) {
                    case "item" -> ITEM.put(c[2], row);
                    case "loot" -> LOOT.put(c[2], row);
                    case "ingredient" -> INGREDIENT.put(c[2], row);
                    case "recipe" -> RECIPE.computeIfAbsent(c[2], k -> new ArrayList<>()).add(row);
                    default -> throw new IllegalStateException(RESOURCE + ": " + line);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Puts the component the key of {@code itemId}'s (null when not known) {@code tag} is now into {@code components}; false when the key has none (it stays
     * custom data). A row of one item ({@code item#key}) goes before a row of the key on any item.
     */
    static boolean component(String itemId, String key, Snbt1201.Tag value, Snbt1201.Compound tag, JsonObject components) {
        Row row = ITEM.get(itemId + "#" + key);
        if (row == null) row = ITEM.get(key);
        if (row == null || !DataConverter1201.nativeBuild.test(row.mod)) return false;
        JsonElement v = json(value);
        if (row.form.startsWith("field:")) {
            // several keys are the fields of one component, which cannot be read without the key it is about
            String[] form = row.form.split(":");
            if (tag.get(form[2]) == null) return false;
            if (form[1].endsWith("?")) {
                form[1] = form[1].substring(0, form[1].length() - 1);
                v = new JsonPrimitive(value instanceof Snbt1201.Num n && n.value().signum() != 0);
            }
            if (!components.has(row.target)) components.add(row.target, new JsonObject());
            components.getAsJsonObject(row.target).add(form[1], v);
            return true;
        }
        if (row.form.equals("lower")) {
            v = new JsonPrimitive(v.getAsString().toLowerCase(Locale.ROOT));
        } else if (row.form.equals("unit")) {
            if (!v.isJsonPrimitive() || !v.getAsBoolean()) return true;
            v = new JsonObject();
        } else if (row.form.startsWith("rename:") && v instanceof JsonObject o) {
            int eq = row.form.indexOf('=');
            JsonElement old = o.remove(row.form.substring("rename:".length(), eq));
            if (old != null) o.add(row.form.substring(eq + 1), old);
        }
        // the current key wins over the one the 1.20.1 build only still read
        if (!components.has(row.target) || key.equals(row.target)) components.add(row.target, v);
        return true;
    }

    /** NBT as the JSON a component's codec reads; NBT writes a flag as the byte 0 or 1. */
    static JsonElement json(Snbt1201.Tag tag) {
        if (tag instanceof Snbt1201.Compound c) {
            JsonObject o = new JsonObject();
            c.entries().forEach((k, v) -> o.add(k, json(v)));
            return o;
        }
        JsonArray a = new JsonArray();
        if (tag instanceof Snbt1201.ListTag l) {
            for (Snbt1201.Tag t : l.items()) a.add(json(t));
            return a;
        }
        if (tag instanceof Snbt1201.ArrayTag l) {
            for (Snbt1201.Num n : l.values()) a.add(new JsonPrimitive(n.value()));
            return a;
        }
        if (tag instanceof Snbt1201.Str s) return new JsonPrimitive(s.value());
        Snbt1201.Num n = (Snbt1201.Num) tag;
        Long whole = n.asLong();
        return n.type() == 'b' && whole != null && (whole == 0 || whole == 1) ? new JsonPrimitive(whole == 1) : new JsonPrimitive(n.value());
    }

    /** A loot function of a mod: the fields the native build reads from an object of their own. */
    static void lootFunction(String function, JsonObject o, DataConverter1201.Ctx c) {
        Row row = LOOT.get(function);
        if (row == null || o.has(row.target) || !DataConverter1201.nativeBuild.test(row.mod)) return;
        JsonObject inner = new JsonObject();
        for (String field : row.form.split(",")) if (o.has(field)) inner.add(field, o.remove(field));
        if (inner.size() == 0) return;
        o.add(row.target, inner);
        c.hit("loot_function");
    }

    /**
     * The stacks in a recipe of a type whose mod runs as its native build, where the serializer reads them with the game's codecs now: Forge's {@code {FluidName, Amount,
     * Tag}} is {@code {id, amount, components}}, and a result of {@code {item, count, nbt}} gets the {@code id} and {@code components} beside them (a
     * serializer that still reads {@code item} finds it).
     */
    static void recipeStacks(JsonElement e, DataConverter1201.Ctx c) {
        if (e instanceof JsonArray a) {
            for (int i = 0; i < a.size(); i++) {
                a.set(i, fluid(a.get(i), c));
                recipeStacks(a.get(i), c);
            }
        } else if (e instanceof JsonObject o) {
            for (String k : new ArrayList<>(o.keySet())) {
                o.add(k, fluid(o.get(k), c));
                if (k.equals("result") || k.equals("results") || k.equals("output") || k.equals("outputs")) {
                    if (o.get(k) instanceof JsonArray list) list.forEach(x -> result(x, c));
                    else result(o.get(k), c);
                }
                recipeStacks(o.get(k), c);
            }
        }
    }

    /** The fields of a native mod's recipe type that changed shape, and its renamed ingredient types; before {@link #recipeStacks}. */
    static void recipe(String type, JsonObject o, DataConverter1201.Ctx c) {
        for (Row row : RECIPE.getOrDefault(type, List.of())) {
            JsonElement value = o.get(row.target);
            String name = row.form.substring(row.form.indexOf(':') + 1);
            if (row.form.startsWith("object:") && value instanceof JsonPrimitive) {
                JsonObject object = new JsonObject();
                object.add(name, value);
                o.add(row.target, object);
                c.hit("recipe_field");
            } else if (row.form.startsWith("stack:")) {
                for (JsonElement e : value instanceof JsonArray a ? a : List.<JsonElement>of()) {
                    if (!(e instanceof JsonObject entry) || !(entry.get("item") instanceof JsonPrimitive)) continue;
                    JsonObject stack = new JsonObject();
                    for (String k : new String[] {"item", "count", "nbt"}) if (entry.has(k)) stack.add(k, entry.remove(k));
                    entry.add(name, DataConverter1201.stack(stack, c, "recipe_result"));
                }
            }
        }
        ingredientTypes(o, c);
    }

    private static void ingredientTypes(JsonElement e, DataConverter1201.Ctx c) {
        if (e instanceof JsonArray a) {
            a.forEach(x -> ingredientTypes(x, c));
        } else if (e instanceof JsonObject o) {
            Row row = o.get("type") instanceof JsonPrimitive p && p.isString() ? INGREDIENT.get(p.getAsString()) : null;
            if (row != null) {
                o.addProperty("type", row.target);
                c.hit("recipe_ingredient");
            }
            for (String k : o.keySet()) ingredientTypes(o.get(k), c);
        }
    }

    private static void result(JsonElement e, DataConverter1201.Ctx c) {
        if (!(e instanceof JsonObject o) || o.has("id") || o.has("type") || !(o.get("item") instanceof JsonPrimitive item) || !item.isString()) return;
        JsonObject stack = DataConverter1201.stack(o, c, "recipe_result");
        o.add("id", stack.get("id"));
        if (stack.has("components")) o.add("components", stack.get("components"));
    }

    private static JsonElement fluid(JsonElement e, DataConverter1201.Ctx c) {
        if (!(e instanceof JsonObject o) || !(o.get("FluidName") instanceof JsonPrimitive name) || !name.isString()) return e;
        JsonObject out = new JsonObject();
        out.add("id", name);
        out.add("amount", o.has("Amount") ? o.get("Amount") : new JsonPrimitive(1000));
        JsonObject components = tag(o.get("Tag"));
        if (components != null) out.add("components", components);
        c.hit("recipe_fluid");
        return out;
    }

    /** The components of a stack's {@code tag}, or null. A potion's keys mean the same on a fluid as on the potion item. */
    private static JsonObject tag(JsonElement nbt) {
        Snbt1201.Compound tag = nbt == null ? null : Snbt1201.parseField(nbt);
        if (tag == null) return null;
        JsonObject components = ItemComponents1201.toComponents("minecraft:potion", tag);
        return components == null || components.size() == 0 ? null : components;
    }

    /**
     * A file of another mod's data pack registry ({@code data/<namespace>/<registry's mod>/<registry>/...}) whose native build is installed: an attribute
     * modifier's operation has a new name, and a stack saved as NBT ({@code {id, Count, tag}}) is {@code {id, count, components}}.
     */
    static void registryFile(String registryMod, JsonElement e, DataConverter1201.Ctx c) {
        if (e instanceof JsonArray a) {
            for (JsonElement x : a) registryFile(registryMod, x, c);
        } else if (e instanceof JsonObject o) {
            String now = o.has("attribute") && o.get("operation") instanceof JsonPrimitive p && p.isString() ? OPERATIONS.get(p.getAsString().toUpperCase(Locale.ROOT)) : null;
            if (now != null && DataConverter1201.nativeBuild.test(registryMod)) {
                o.addProperty("operation", now);
                c.hit("attribute_operation");
            }
            if (o.has("id") && o.has("Count") && !o.has("count") && DataConverter1201.nativeBuild.test(registryMod)) {
                o.add("count", o.remove("Count"));
                JsonObject components = tag(o.remove("tag"));
                if (components != null) o.add("components", components);
                c.hit("registry_stack");
            }
            for (String k : o.keySet()) registryFile(registryMod, o.get(k), c);
        }
    }
}
