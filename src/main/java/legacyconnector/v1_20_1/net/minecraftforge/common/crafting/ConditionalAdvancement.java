package legacyconnector.v1_20_1.net.minecraftforge.common.crafting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.advancements.Advancement;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.AdvancementCompat;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyFinishedRecipe;

/**
 * Forge 1.20.1's conditional advancement: alternatives, each an advancement with the conditions under which it applies, written as
 * {@code {"advancements": [{"conditions": [..], "advancement": {..}}, ..]}} (what a data generator's conditional recipe hands out as its advancement).
 * 1.21.1 has no such wrapper; the builder writes the same JSON, with each condition as NeoForge's codec writes it, and {@link #processConditional} picks
 * the first alternative whose conditions hold, as Forge's did.
 */
public final class ConditionalAdvancement {
    private ConditionalAdvancement() {
    }

    public static Builder builder() {
        return new Builder();
    }

    /** The advancement of the first alternative whose conditions all hold; null when none does. A JSON without alternatives is returned as it is. */
    public static JsonObject processConditional(JsonObject json, ICondition.IContext context) {
        JsonArray entries = json.has("advancements") ? json.getAsJsonArray("advancements") : null;
        if (entries == null) return json;
        for (JsonElement e : entries) {
            if (!e.isJsonObject()) throw new JsonParseException("Invalid advancement entry: " + e);
            JsonObject entry = e.getAsJsonObject();
            boolean ok = true;
            if (entry.has("conditions")) {
                for (JsonElement c : entry.getAsJsonArray("conditions")) {
                    ICondition condition = ICondition.CODEC.parse(JsonOps.INSTANCE, c).getOrThrow(JsonParseException::new);
                    if (!condition.test(context)) {
                        ok = false;
                        break;
                    }
                }
            }
            if (ok) return entry.getAsJsonObject("advancement");
        }
        return null;
    }

    public static final class Builder {
        private final List<JsonArray> conditions = new ArrayList<>();
        private final List<Supplier<JsonElement>> advancements = new ArrayList<>();
        private JsonArray current = new JsonArray();
        private boolean locked;

        public Builder addCondition(ICondition condition) {
            if (locked) throw new IllegalStateException("Attempted to modify finished builder");
            current.add(ICondition.CODEC.encodeStart(JsonOps.INSTANCE, condition).getOrThrow(JsonParseException::new));
            return this;
        }

        public Builder addAdvancement(Consumer<Consumer<Advancement.Builder>> callable) {
            if (locked) throw new IllegalStateException("Attempted to modify finished builder");
            callable.accept(this::addAdvancement);
            return this;
        }

        public Builder addAdvancement(Advancement.Builder advancement) {
            return addAdvancement(() -> AdvancementCompat.builderToJson(advancement));
        }

        /** The advancement of a data generator's recipe ({@code FinishedRecipe.serializeAdvancement()}). */
        public Builder addAdvancement(LegacyFinishedRecipe recipe) {
            return addAdvancement(recipe::serializeAdvancement);
        }

        private Builder addAdvancement(Supplier<JsonElement> advancement) {
            if (locked) throw new IllegalStateException("Attempted to modify finished builder");
            if (current.isEmpty()) throw new IllegalStateException("Can not add an advancement with no conditions");
            conditions.add(current);
            advancements.add(advancement);
            current = new JsonArray();
            return this;
        }

        public JsonObject write() {
            if (!locked) {
                if (!current.isEmpty()) throw new IllegalStateException("Invalid builder state: orphaned conditions");
                if (conditions.isEmpty()) throw new IllegalStateException("Invalid builder state: no conditions");
                locked = true;
            }
            JsonArray entries = new JsonArray();
            for (int i = 0; i < conditions.size(); i++) {
                JsonObject entry = new JsonObject();
                entry.add("conditions", conditions.get(i));
                entry.add("advancement", advancements.get(i).get());
                entries.add(entry);
            }
            JsonObject json = new JsonObject();
            json.add("advancements", entries);
            return json;
        }
    }
}
