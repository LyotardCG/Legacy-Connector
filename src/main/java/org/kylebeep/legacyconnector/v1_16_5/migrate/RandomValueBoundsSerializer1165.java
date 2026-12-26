package org.kylebeep.legacyconnector.v1_16_5.migrate;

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
        if (!(range.min() instanceof ConstantValue low) || !(range.max() instanceof ConstantValue high)) {
            // a 1.17+ provider whose bounds are providers themselves (the 1.17 to 1.20.1 loot context uses this adapter too): no 1.16 form, the game's codec writes it
            return net.minecraft.world.level.storage.loot.providers.number.NumberProviders.CODEC
                    .encodeStart(com.mojang.serialization.JsonOps.INSTANCE, range).getOrThrow(JsonParseException::new);
        }
        float min = low.value();
        float max = high.value();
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
}
