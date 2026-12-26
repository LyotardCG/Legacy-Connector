package org.kylebeep.legacyconnector.loader.resource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 1.18.2 world generation shapes 1.19 changed, found by their shape (the 1.19+ form never has the old keys), anywhere in a worldgen or dimension file:
 * <ul>
 *   <li>A disk's configuration {@code {state, radius, half_height, targets: [states]}}: 1.19.3 takes {@code {state_provider, target, radius,
 *       half_height}}. 1.18.2 replaced any block of a target's block with the state ({@code matching_blocks}); for a disk of a falling block it put
 *       sandstone (red sandstone under red sand) where the block would hang over air, as 1.21.1's vanilla sand disk does with a rule. The vanilla
 *       falling blocks are known here; a mod's own falling block is not (the data is converted before its blocks exist), so its disk gets no rule.
 *       A mod's own feature type may use the same configuration.</li>
 *   <li>{@code leave_vine} without a probability: 1.18.2 hung a vine on each free side with a chance of 1 in 4 (1.19 made it the parameter,
 *       vanilla's 0.25).</li>
 *   <li>A dimension's generator whose settings are written inline in the 1.18.2 form ({@link NoiseSettings1182}).</li>
 * </ul>
 */
final class Worldgen1182 {
    /** The layer's disk and ice patch of 1.18.2: with the check for water, and for a snow block, that 1.19 took out of the features. */
    static final String DISK = "legacyconnector:disk_1182", ICE_PATCH = "legacyconnector:ice_patch_1171";

    private Worldgen1182() {}

    /** Rewrites in place; answers how many shapes were converted. */
    static int convert(JsonElement e) {
        int n = 0;
        if (e instanceof JsonArray a) {
            for (JsonElement x : a) n += convert(x);
            return n;
        }
        if (!(e instanceof JsonObject o)) return 0;
        for (Map.Entry<String, JsonElement> entry : o.entrySet()) n += convert(entry.getValue());
        String type = o.get("type") instanceof JsonPrimitive p && p.isString() ? p.getAsString() : "";
        boolean ice = type.equals("minecraft:ice_patch") || type.equals("ice_patch");
        if ((ice || type.equals("minecraft:disk") || type.equals("disk")) && o.get("config") instanceof JsonObject config && isOldDisk(config)) {
            o.addProperty("type", ice ? ICE_PATCH : DISK);
            o.add("config", disk(config));
            n++;
        } else if (!type.isEmpty() && !type.startsWith("minecraft:") && type.contains(":") && o.get("config") instanceof JsonObject config && isOldDisk(config)
                && config.has("radius") && config.has("half_height")) {
            // a mod's feature with a disk's configuration (Twilight Forest's soil patches): the game's codec reads the new keys, a codec of the mod's own
            // the old ones, which stay
            disk(config).entrySet().forEach(key -> config.add(key.getKey(), key.getValue()));
            n++;
        }
        if ((type.equals("minecraft:leave_vine") || type.equals("leave_vine")) && !o.has("probability")) {
            o.addProperty("probability", 0.25);
            n++;
        }
        if (o.get("settings") instanceof JsonObject settings && NoiseSettings1182.is1182(settings)) {
            NoiseSettings1182.convert(settings);
            n++;
        }
        return n;
    }

    /** The vanilla blocks that were a {@code FallingBlock} in 1.18.2, besides the concrete powders (1.18.2 {@code BaseDiskFeature} asked for any). */
    private static final Set<String> FALLING = Set.of("minecraft:sand", "minecraft:red_sand", "minecraft:gravel", "minecraft:anvil", "minecraft:chipped_anvil",
            "minecraft:damaged_anvil", "minecraft:dragon_egg");

    static boolean isOldDisk(JsonObject config) {
        return config.has("targets") && config.has("state") && !config.has("target") && !config.has("state_provider");
    }

    private static JsonObject disk(JsonObject old) {
        JsonObject state = old.get("state") instanceof JsonObject s ? s : new JsonObject();
        JsonObject provider = new JsonObject();
        provider.add("fallback", simple(state));
        JsonArray rules = new JsonArray();
        String name = state.get("Name") instanceof JsonPrimitive p ? p.getAsString() : "";
        if (FALLING.contains(name) || name.endsWith("_concrete_powder") && name.startsWith("minecraft:")) {
            JsonObject rule = new JsonObject();
            JsonObject ifTrue = new JsonObject();
            ifTrue.addProperty("type", "minecraft:matching_blocks");
            JsonArray offset = new JsonArray();
            offset.add(0);
            offset.add(-1);
            offset.add(0);
            ifTrue.add("offset", offset);
            ifTrue.addProperty("blocks", "minecraft:air");
            rule.add("if_true", ifTrue);
            JsonObject sandstone = new JsonObject();
            sandstone.addProperty("Name", name.equals("minecraft:red_sand") ? "minecraft:red_sandstone" : "minecraft:sandstone");
            rule.add("then", simple(sandstone));
            rules.add(rule);
        }
        provider.add("rules", rules);

        Set<String> blocks = new LinkedHashSet<>();
        if (old.get("targets") instanceof JsonArray targets) {
            for (JsonElement t : targets) {
                if (t instanceof JsonObject ts && ts.get("Name") instanceof JsonPrimitive p) blocks.add(p.getAsString());
            }
        }
        JsonObject target = new JsonObject();
        target.addProperty("type", "minecraft:matching_blocks");
        JsonArray list = new JsonArray();
        blocks.forEach(list::add);
        target.add("blocks", list);

        JsonObject out = new JsonObject();
        out.add("state_provider", provider);
        out.add("target", target);
        out.add("radius", old.has("radius") ? old.get("radius") : new JsonPrimitive(1));
        out.add("half_height", old.has("half_height") ? old.get("half_height") : new JsonPrimitive(1));
        return out;
    }

    private static JsonObject simple(JsonObject state) {
        JsonObject p = new JsonObject();
        p.addProperty("type", "minecraft:simple_state_provider");
        p.add("state", state);
        return p;
    }
}
