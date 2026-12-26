package org.kylebeep.legacyconnector.compat.mods.avp;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * AliensVsPredator (1.12.2) writes the names of its own mobs into config/avp/config.json on the first start (whom facehuggers leave alone,
 * which host gives which alien) and never makes the lists again. Versions of the layer before 2026-12-01 registered those mobs as
 * "minecraft:facehugger" instead of "avp:facehugger" (#337). A file from that time names no alien the game knows now, so facehuggers catch
 * xenomorphs and each other. Such names get the mod's id; everything else in the file, a player's own changes included, stays.
 */
public final class SavedEntityNames {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/AVP");

    private SavedEntityNames() {}

    /** Before the mod reads the file (a static initializer of its main class does). {@code vanilla}: whether the game of 1.12.2 or of today has a mob of this path. */
    public static void repair(Path configDir, Predicate<String> vanilla) {
        Path file = configDir.resolve("avp").resolve("config.json");
        if (!Files.isRegularFile(file)) return;
        try {
            String text = Files.readString(file), fixed = repaired(text, vanilla);
            if (fixed == null) return;
            keepOld(file);
            Files.writeString(file, fixed);
            LOG.info("config/avp/config.json named the mod's mobs as an older version of the layer registered them (minecraft:...): they are avp:... again");
        } catch (IOException | RuntimeException e) {
            LOG.warn("Could not check the mob names in {}: {}", file, e.toString());
        }
    }

    /** Keeps the file as it was before the layer's first change beside it. */
    static void keepOld(Path file) throws IOException {
        Path old = file.resolveSibling("config.json.before-repair");
        if (!Files.exists(old)) Files.copy(file, old);
    }

    /** The file's text with the mod's mobs under its own id, or null when there is nothing to change. */
    static String repaired(String text, Predicate<String> vanilla) {
        if (!(JsonParser.parseString(text) instanceof JsonObject root)) return null;
        boolean changed = false;
        for (String part : new String[] {"parasites", "embryos"}) if (root.has(part)) changed |= walk(root.get(part), vanilla);
        return changed ? new GsonBuilder().setPrettyPrinting().serializeNulls().create().toJson(root) : null;
    }

    private static boolean walk(JsonElement in, Predicate<String> vanilla) {
        boolean changed = false;
        if (in instanceof JsonArray list) {
            for (int i = 0; i < list.size(); i++) {
                JsonPrimitive name = renamed(list.get(i), vanilla);
                if (name != null) list.set(i, name);
                changed |= name != null || walk(list.get(i), vanilla);
            }
        } else if (in instanceof JsonObject object) {
            for (var e : object.entrySet()) {
                JsonPrimitive name = renamed(e.getValue(), vanilla);
                if (name != null) e.setValue(name);
                changed |= name != null || walk(e.getValue(), vanilla);
            }
        }
        return changed;
    }

    private static JsonPrimitive renamed(JsonElement value, Predicate<String> vanilla) {
        if (!(value instanceof JsonPrimitive p) || !p.isString() || !p.getAsString().startsWith("minecraft:")) return null;
        String path = p.getAsString().substring("minecraft:".length());
        return vanilla.test(path) ? null : new JsonPrimitive("avp:" + path);
    }
}
