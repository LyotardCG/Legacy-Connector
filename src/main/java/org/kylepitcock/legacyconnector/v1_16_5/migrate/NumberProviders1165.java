package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.mojang.serialization.JsonOps;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.minecraft.world.level.storage.loot.providers.number.NumberProviders;

/**
 * 1.16's {@code RandomIntGenerators.deserialize/serialize(json, context)} (the loader renames the class to {@code NumberProviders}): the loot ranges a
 * mod reads from and writes to its own JSON (loot functions, structure configs). 1.17 replaced them with number providers read by a codec. 1.16's JSON
 * still reads: a number is a constant, {@code {"min", "max"}} without a type is a uniform range (1.16's default type; 1.17 needs the type), and a
 * typed object ({@code minecraft:uniform}, {@code minecraft:binomial} with n and p) is the same in both.
 */
public final class NumberProviders1165 {
    private NumberProviders1165() {}

    public static NumberProvider deserialize(JsonElement json, JsonDeserializationContext context) {
        return NumberProviders.CODEC.parse(JsonOps.INSTANCE, upgrade(json)).getOrThrow(JsonParseException::new);
    }

    public static JsonElement serialize(NumberProvider provider, JsonSerializationContext context) {
        return NumberProviders.CODEC.encodeStart(JsonOps.INSTANCE, provider).getOrThrow(JsonParseException::new);
    }

    /** 1.16's untyped uniform range gets 1.17's type. */
    static JsonElement upgrade(JsonElement json) {
        if (json instanceof JsonObject o && !o.has("type") && o.has("min") && o.has("max")) {
            JsonObject typed = o.deepCopy();
            typed.addProperty("type", "minecraft:uniform");
            return typed;
        }
        return json;
    }
}
