package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import java.lang.reflect.Type;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

/**
 * 1.16's {@code RandomValueBounds.Serializer}, the Gson adapter of the loot "random value range" (1.17 made the range a number provider,
 * {@code UniformGenerator}, which the class itself maps to). Mods register it with their own Gson to read ranges in their data files (Apotheosis'
 * boss gear and affixes): a number is a fixed value, an object has {@code min} and {@code max}, as 1.16 read them. The legacy loot Gson builders
 * ({@code LegacyLootDeserializers}) register it for the range type itself, as 1.16's did: their number provider adapter alone reads {@code 2} as a
 * constant, which a mod asking for a range (MineColonies' loot table analyzer: {@code fromJson(count, RandomValueRange.class)}) cannot take.
 */
public final class RandomValueBoundsSerializer1165 implements JsonDeserializer<UniformGenerator>, JsonSerializer<UniformGenerator> {
    public RandomValueBoundsSerializer1165() {}

    @Override
    public UniformGenerator deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
        if (GsonHelper.isNumberValue(json)) {
            float value = GsonHelper.convertToFloat(json, "value");
            return UniformGenerator.between(value, value);
        }
        JsonObject o = GsonHelper.convertToJsonObject(json, "value");
        if (o.has("type") || !GsonHelper.isNumberValue(o, "min") || !GsonHelper.isNumberValue(o, "max")) {
            // a 1.17+ uniform number provider (its bounds may be providers themselves): read by the game's codec
            NumberProvider p = net.minecraft.world.level.storage.loot.providers.number.NumberProviders.CODEC
                    .parse(com.mojang.serialization.JsonOps.INSTANCE, o.has("type") ? o : withType(o)).getOrThrow(JsonParseException::new);
            if (p instanceof UniformGenerator u) return u;
            if (p instanceof ConstantValue c) return UniformGenerator.between(c.value(), c.value());
            throw new JsonParseException("Not a value range: " + json);
        }
        return UniformGenerator.between(GsonHelper.getAsFloat(o, "min"), GsonHelper.getAsFloat(o, "max"));
    }

    @Override
    public JsonElement serialize(UniformGenerator range, Type type, JsonSerializationContext context) {
        float min = constant(range.min());
        float max = constant(range.max());
        if (min == max) return new JsonPrimitive(min);
        JsonObject o = new JsonObject();
        o.addProperty("min", min);
        o.addProperty("max", max);
        return o;
    }

    private static JsonObject withType(JsonObject o) {
        JsonObject copy = o.deepCopy();
        copy.addProperty("type", "minecraft:uniform");
        return copy;
    }

    /** A bound of a 1.16 range is a fixed number; a provider of another kind (not made from 1.16 data) writes 0. */
    private static float constant(NumberProvider p) {
        return p instanceof ConstantValue c ? c.value() : 0F;
    }
}
