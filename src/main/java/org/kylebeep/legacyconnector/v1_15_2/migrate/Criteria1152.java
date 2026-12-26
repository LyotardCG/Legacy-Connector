package org.kylebeep.legacyconnector.v1_15_2.migrate;

import com.google.gson.Gson;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import java.lang.reflect.Type;
import net.minecraft.advancements.CriterionTriggerInstance;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyCriterionInstance;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyDeserializationContext;

/**
 * Forward stage A0 (1.15.2), advancement triggers of mods: 1.15 had no player predicate, read the conditions with Gson's own context
 * ({@code createInstance(json, context)}), wrote them without one ({@code serializeToJson()}) and triggered on the player's advancements.
 */
public final class Criteria1152 {
    private static final Gson GSON = new Gson();
    private static final JsonDeserializationContext CONTEXT = new JsonDeserializationContext() {
        @Override
        public <T> T deserialize(JsonElement json, Type type) {
            return GSON.fromJson(json, type);
        }
    };

    private Criteria1152() {}

    /** Bridge argument: the Gson context a 1.15 {@code createInstance(json, context)} takes. */
    public static JsonDeserializationContext gson(LegacyDeserializationContext context) {
        return CONTEXT;
    }

    /** Bridge result: the mod's instance ({@code CriterionTriggerInstance} in 1.15's generic signature) as the layer's base. */
    public static LegacyCriterionInstance instance(CriterionTriggerInstance instance) {
        return (LegacyCriterionInstance) instance;
    }

    /** Bridge result of a 1.15 {@code serializeToJson()} (its default answered JSON null: no conditions). */
    public static JsonObject object(JsonElement json) {
        return json != null && json.isJsonObject() ? json.getAsJsonObject() : new JsonObject();
    }

    /** {@code super.serializeToJson()} of 1.15's {@code AbstractCriterionTriggerInstance}: JSON null. */
    public static JsonElement noConditions(Object instance) {
        return JsonNull.INSTANCE;
    }

    /** {@code instance.serializeToJson()} of 1.15, asked of any instance: its conditions as JSON. */
    public static JsonElement conditions(Object instance) {
        return instance instanceof org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyCriterionInstance own
                ? own.serializeToJson(org.kylebeep.legacyconnector.v1_20_1.migrate.LegacySerializationContext.INSTANCE) : JsonNull.INSTANCE;
    }

    /** {@code trigger(playerAdvancements, test)}: the player they belong to (1.16 takes the player). */
    public static ServerPlayer player(PlayerAdvancements advancements) {
        return advancements.player;
    }
}
