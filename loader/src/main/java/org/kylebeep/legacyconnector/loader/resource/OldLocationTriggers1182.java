package org.kylebeep.legacyconnector.loader.resource;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.kylebeep.legacyconnector.loader.LegacyVersion;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The advancement triggers that were a {@code LocationTrigger} up to 1.18.2 ({@code location}, {@code slept_in_bed}, {@code hero_of_the_village},
 * {@code voluntary_exile}). Their conditions held the place itself: directly in 1.13.2 to 1.15.2, under {@code location} or directly from 1.16. 1.19 made
 * them {@code PlayerTrigger}s, which read {@code player} only and ignore the place, so every such advancement was granted at once. Here the place becomes a
 * condition on the player, next to those the criterion already had.
 *
 * <p>The biome and the structure are the layer's own condition ({@code legacyconnector:old_place}, {@code OldPlace1182}): from 1.16 on a name nothing
 * registered was a place never entered, while 1.21.1's location predicate fails the whole advancement; and until 1.17.1 the structure is a name of the
 * structure feature map, not a structure of the world.
 */
public final class OldLocationTriggers1182 {
    private OldLocationTriggers1182() {}

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();
    private static final Set<String> TRIGGERS = Set.of("minecraft:location", "minecraft:slept_in_bed", "minecraft:hero_of_the_village", "minecraft:voluntary_exile");
    /** What {@code LocationPredicate.fromJson} read next to the biome and the feature: 1.13.2 and 1.14.4, 1.15.2, 1.16.5 to 1.18.2. Other keys were ignored. */
    private static final List<String> KEYS_1144 = List.of("position", "dimension");
    private static final List<String> KEYS_1152 = List.of("position", "dimension", "light", "block", "fluid");
    private static final List<String> KEYS_1165 = List.of("position", "dimension", "smokey", "light", "block", "fluid");

    /** @param source the Minecraft version of the jar, 1.18.2 or older */
    public static Map<String, byte[]> convertAll(Map<String, byte[]> entries, String source, DataConverter1201.Stats stats) {
        Map<String, byte[]> out = new LinkedHashMap<>(entries);
        for (var e : entries.entrySet()) {
            String name = e.getKey();
            if (!name.endsWith(".json") || !name.contains("/advancements/") || !(name.startsWith("data/") || name.contains("/data/"))) continue;
            try {
                JsonElement root = JsonParser.parseString(new String(e.getValue(), StandardCharsets.UTF_8));
                if (root.isJsonObject() && advancement(root.getAsJsonObject(), source, stats)) {
                    out.put(name, GSON.toJson(root).getBytes(StandardCharsets.UTF_8));
                }
            } catch (RuntimeException ex) {
                stats.add("1182_convert_failed");
            }
        }
        return out;
    }

    private static boolean advancement(JsonObject adv, String source, DataConverter1201.Stats stats) {
        boolean changed = false;
        if (adv.get("advancements") instanceof JsonArray conditional) { // Forge's conditional advancement
            for (JsonElement b : conditional) {
                if (b instanceof JsonObject o && o.get("advancement") instanceof JsonObject inner) changed |= advancement(inner, source, stats);
            }
        }
        if (!(adv.get("criteria") instanceof JsonObject criteria)) return changed;
        for (JsonElement c : criteria.asMap().values()) {
            if (!(c instanceof JsonObject criterion) || !DataConverter1201.isString(criterion.get("trigger"))) continue;
            if (!TRIGGERS.contains(id(criterion.get("trigger").getAsString())) || !(criterion.get("conditions") instanceof JsonObject conditions)) continue;
            JsonObject now = conditions(conditions, source);
            if (now.equals(conditions)) continue;
            criterion.add("conditions", now);
            stats.add("1182_location_trigger");
            changed = true;
        }
        return changed;
    }

    static JsonObject conditions(JsonObject old, String source) {
        boolean inline = List.of(LegacyVersion.V1_13_2.id(), LegacyVersion.V1_14_4.id(), LegacyVersion.V1_15_2.id()).contains(source);
        JsonObject place = !inline && old.get("location") instanceof JsonObject location ? location : old;
        JsonArray player = new JsonArray();
        // the player's own conditions came with 1.16: a list of loot conditions or one entity predicate
        JsonElement had = inline ? null : old.get("player");
        if (had instanceof JsonArray list) player.addAll(list);
        else if (had instanceof JsonObject predicate) player.add(entityProperties(predicate));

        JsonObject location = new JsonObject();
        for (String key : !inline ? KEYS_1165 : source.equals(LegacyVersion.V1_15_2.id()) ? KEYS_1152 : KEYS_1144) {
            JsonElement value = place.get(key);
            if (value != null && !value.isJsonNull()) location.add(key, value);
        }
        if (!location.isEmpty()) {
            JsonObject predicate = new JsonObject();
            predicate.add("location", location);
            player.add(entityProperties(predicate));
        }
        JsonObject named = new JsonObject();
        if (DataConverter1201.isString(place.get("biome"))) {
            String biome = id(place.get("biome").getAsString());
            String now = VanillaBiomes.current(biome);
            named.addProperty("biome", now == null ? biome : now); // a biome the game removed is one nobody enters
        }
        if (DataConverter1201.isString(place.get("feature"))) {
            String feature = place.get("feature").getAsString();
            if (source.equals(LegacyVersion.V1_18_2.id())) named.addProperty("structure", id(feature));
            else named.addProperty("feature", feature);
        }
        if (!named.isEmpty()) {
            named.addProperty("condition", "legacyconnector:old_place");
            player.add(named);
        }
        JsonObject out = new JsonObject();
        if (!player.isEmpty()) out.add("player", player);
        return out;
    }

    private static JsonObject entityProperties(JsonObject predicate) {
        JsonObject o = new JsonObject();
        o.addProperty("condition", "minecraft:entity_properties");
        o.addProperty("entity", "this");
        o.add("predicate", predicate);
        return o;
    }

    private static String id(String name) {
        return name.indexOf(':') < 0 ? "minecraft:" + name : name;
    }
}
